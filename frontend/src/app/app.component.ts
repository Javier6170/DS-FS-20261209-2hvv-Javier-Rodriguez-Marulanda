import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, OnInit, ViewChild, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TimeoutError } from 'rxjs';
import {
  ApiError,
  SESSION,
  WithdrawalCreatedResponse,
  WithdrawalItem,
  WithdrawalSummary
} from './withdrawal.models';
import { WithdrawalService } from './withdrawal.service';
import { amountValidator, documentValidator, formatColombia, formatMoney } from './withdrawal.validators';

@Component({
  selector: 'app-root',
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly withdrawals = inject(WithdrawalService);

  readonly session = SESSION;
  readonly form = this.fb.nonNullable.group({
    cuenta: [SESSION.cuentas[0].numero, Validators.required],
    monto: [null as number | null, amountValidator],
    beneficiario: ['self', Validators.required],
    tipoDocumento: ['CC'],
    numeroDocumento: ['']
  });

  summary: WithdrawalSummary | null = null;
  orders: WithdrawalItem[] = [];
  created: WithdrawalCreatedResponse | null = null;
  loading = false;
  submitting = false;
  listError = '';
  businessError = '';
  networkNotice = '';
  fieldErrors: Record<string, string> = {};
  page = 1;
  nextCursor: string | null = null;
  private readonly cursorHistory: Array<string | null> = [null];
  private currentCursor: string | null = null;

  @ViewChild('amountInput') amountInput?: ElementRef<HTMLInputElement>;
  @ViewChild('documentInput') documentInput?: ElementRef<HTMLInputElement>;
  @ViewChild('businessAlert') businessAlert?: ElementRef<HTMLElement>;

  ngOnInit(): void {
    this.loadList(null);
    this.form.controls.cuenta.valueChanges.subscribe(() => {
      this.page = 1;
      this.cursorHistory.splice(0, this.cursorHistory.length, null);
      this.loadList(null);
    });
  }

  get otherBeneficiary(): boolean {
    return this.form.controls.beneficiario.value === 'other';
  }

  amountError(): string {
    if (this.fieldErrors['monto']) {
      return this.fieldErrors['monto'];
    }
    const control = this.form.controls.monto;
    if (!control.touched || !control.errors) {
      return '';
    }
    if (control.errors['required']) {
      return 'El monto es obligatorio';
    }
    if (control.errors['integer']) {
      return 'El monto debe ser un entero en pesos';
    }
    if (control.errors['range']) {
      return 'El monto debe estar entre 20000 y 2000000';
    }
    if (control.errors['bills']) {
      return 'El cajero no puede entregar ese monto';
    }
    return '';
  }

  documentError(): string {
    if (this.fieldErrors['beneficiario.numeroDocumento'] || this.fieldErrors['numeroDocumento']) {
      return this.fieldErrors['beneficiario.numeroDocumento'] || this.fieldErrors['numeroDocumento'];
    }
    if (!this.otherBeneficiary || !this.form.controls.numeroDocumento.touched) {
      return '';
    }
    return documentValidator(this.form.controls.tipoDocumento.value, this.form.controls.numeroDocumento.value) ?? '';
  }

  typeError(): string {
    return this.fieldErrors['beneficiario.tipoDocumento'] || this.fieldErrors['tipoDocumento'] || '';
  }

  accountError(): string {
    return this.fieldErrors['cuenta'] || '';
  }

  submit(): void {
    this.form.markAllAsTouched();
    this.fieldErrors = {};
    this.businessError = '';
    this.networkNotice = '';
    if (this.otherBeneficiary) {
      const documentMessage = documentValidator(
        this.form.controls.tipoDocumento.value,
        this.form.controls.numeroDocumento.value
      );
      if (documentMessage) {
        this.fieldErrors['numeroDocumento'] = documentMessage;
      }
    }
    if (this.form.invalid || this.documentError()) {
      this.focusFirstError();
      return;
    }
    const self = !this.otherBeneficiary;
    const payload = {
      cuenta: this.form.controls.cuenta.value,
      monto: Number(this.form.controls.monto.value),
      beneficiario: {
        tipoDocumento: self ? SESSION.tipoDocumento : this.form.controls.tipoDocumento.value,
        numeroDocumento: self ? SESSION.numeroDocumento : this.form.controls.numeroDocumento.value
      }
    };
    this.submitting = true;
    this.withdrawals.create(payload).subscribe({
      next: (response) => {
        this.created = response;
        this.submitting = false;
        this.page = 1;
        this.cursorHistory.splice(0, this.cursorHistory.length, null);
        this.loadList(null);
      },
      error: (error: unknown) => {
        this.submitting = false;
        this.handleCreateError(error);
      }
    });
  }

  hideCode(): void {
    this.created = null;
  }

  refresh(): void {
    this.loadList(this.currentCursor);
  }

  nextPage(): void {
    if (!this.nextCursor) {
      return;
    }
    this.cursorHistory.push(this.nextCursor);
    this.page += 1;
    this.loadList(this.nextCursor);
  }

  previousPage(): void {
    if (this.page <= 1) {
      return;
    }
    this.cursorHistory.pop();
    this.page -= 1;
    this.loadList(this.cursorHistory[this.cursorHistory.length - 1] ?? null);
  }

  money(value: number): string {
    return formatMoney(value);
  }

  date(value: string | null): string {
    return formatColombia(value);
  }

  statusClass(status: string): string {
    if (status === 'VIGENTE') {
      return 'bg-emerald-50 text-emerald-800';
    }
    if (status === 'COBRADA') {
      return 'bg-sky-50 text-sky-800';
    }
    if (status === 'ANULADA') {
      return 'bg-slate-100 text-slate-800';
    }
    return 'bg-amber-50 text-amber-900';
  }

  private loadList(cursor: string | null): void {
    this.currentCursor = cursor;
    this.loading = true;
    this.listError = '';
    this.withdrawals.list(this.form.controls.cuenta.value, cursor).subscribe({
      next: (response) => {
        this.summary = response.resumen;
        this.orders = response.ordenes;
        this.nextCursor = response.siguiente;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.listError = 'No fue posible consultar las órdenes de la cuenta';
      }
    });
  }

  private handleCreateError(error: unknown): void {
    if (error instanceof TimeoutError || (error instanceof HttpErrorResponse && (error.status === 504 || error.status === 0))) {
      this.networkNotice = 'La solicitud pudo haberse creado. Revisa la lista antes de generar otra orden. El código no se puede recuperar.';
      this.loadList(null);
      return;
    }
    if (!(error instanceof HttpErrorResponse)) {
      this.businessError = 'No fue posible crear la orden';
      return;
    }
    const body = error.error as ApiError | null;
    if (error.status === 400 && body?.campos?.length) {
      for (const issue of body.campos) {
        this.fieldErrors[issue.campo] = issue.mensaje;
      }
      this.focusFirstError();
      return;
    }
    this.businessError = body?.mensaje || 'No fue posible crear la orden';
    queueMicrotask(() => this.businessAlert?.nativeElement.focus());
  }

  private focusFirstError(): void {
    if (this.amountError()) {
      this.amountInput?.nativeElement.focus();
      return;
    }
    if (this.documentError()) {
      this.documentInput?.nativeElement.focus();
    }
  }
}
