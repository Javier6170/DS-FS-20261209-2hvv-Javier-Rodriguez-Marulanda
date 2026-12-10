import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import axe from 'axe-core';
import { AppComponent } from './app.component';

describe('AppComponent', () => {
  let fixture: ComponentFixture<AppComponent>;
  let http: HttpTestingController;

  const listResponse = {
    resumen: { saldoDisponible: 1450000, cupoDisponibleHoy: 1000000, ordenesVigentes: 1 },
    ordenes: [
      {
        id: 'RT-2026-0000990',
        estado: 'VIGENTE',
        monto: 400000,
        beneficiario: { tipoDocumento: 'CC', numeroDocumento: 'XXXXXX8877' },
        creadaEn: '2026-12-15T14:48:30Z',
        expiraEn: '2026-12-15T15:18:30Z',
        cobradaEn: null
      }
    ],
    siguiente: null
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    fixture = TestBed.createComponent(AppComponent);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne((request) => request.url === '/v1/retiros').flush(listResponse);
    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
  });

  it('shows the summary and masked beneficiary', () => {
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Retiro sin tarjeta');
    expect(text).toContain('XXXXXX8877');
    expect(text).toContain('RT-2026-0000990');
  });

  it('rejects an amount the ATM cannot dispense', () => {
    const component = fixture.componentInstance;
    component.form.controls.monto.setValue(30000);
    component.form.controls.monto.markAsTouched();
    component.submit();
    fixture.detectChanges();
    expect(component.amountError()).toContain('cajero');
    http.expectNone((request) => request.method === 'POST');
  });

  it('sends the session document when the beneficiary is the customer', () => {
    const component = fixture.componentInstance;
    component.form.controls.monto.setValue(40000);
    component.submit();
    const request = http.expectOne((item) => item.method === 'POST');
    expect(request.request.body.beneficiario).toEqual({ tipoDocumento: 'CC', numeroDocumento: '79845120' });
    expect(request.request.headers.get('X-Cliente-Id')).toBe('P-4101');
    request.flush({
      id: 'RT-2026-0000992',
      estado: 'VIGENTE',
      codigo: '483920',
      cuenta: 'XXXXXX5581',
      monto: 40000,
      beneficiario: { tipoDocumento: 'CC', numeroDocumento: 'XXXX5120' },
      creadaEn: '2026-12-15T15:00:00Z',
      expiraEn: '2026-12-15T15:30:00Z',
      saldoDisponible: 1410000,
      cupoDisponibleHoy: 960000
    });
    fixture.detectChanges();
    http.expectOne((item) => item.method === 'GET').flush(listResponse);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('483920');
    expect(document.activeElement).toBe(fixture.nativeElement.querySelector('[aria-labelledby="codigo-title"]'));
    component.hideCode();
    fixture.detectChanges();
    expect(document.activeElement).toBe(fixture.nativeElement.querySelector('#monto'));
    expect(fixture.nativeElement.textContent).not.toContain('483920');
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });

  it('maps field errors from the API', () => {
    const component = fixture.componentInstance;
    component.form.controls.monto.setValue(40000);
    component.submit();
    const request = http.expectOne((item) => item.method === 'POST');
    request.flush(
      { codigo: 'DATOS_INVALIDOS', mensaje: 'La solicitud tiene datos inválidos', campos: [{ campo: 'monto', mensaje: 'El cajero no puede entregar ese monto' }] },
      { status: 400, statusText: 'Bad Request' }
    );
    fixture.detectChanges();
    expect(component.amountError()).toContain('cajero');
  });

  it('shows a business error as a general message', () => {
    const component = fixture.componentInstance;
    component.form.controls.monto.setValue(40000);
    component.submit();
    const request = http.expectOne((item) => item.method === 'POST');
    request.flush(
      { codigo: 'SALDO_INSUFICIENTE', mensaje: 'El saldo disponible no cubre el monto', campos: [] },
      { status: 422, statusText: 'Unprocessable Entity' }
    );
    fixture.detectChanges();
    expect(component.businessError).toContain('saldo disponible');
    expect(document.activeElement).toBe(fixture.nativeElement.querySelector('[role="alert"]'));
  });

  it('sends the typed document when the beneficiary is another person', () => {
    const component = fixture.componentInstance;
    component.form.controls.beneficiario.setValue('other');
    component.form.controls.tipoDocumento.setValue('CE');
    component.form.controls.numeroDocumento.setValue('4471203');
    component.form.controls.monto.setValue(40000);
    component.submit();
    const request = http.expectOne((item) => item.method === 'POST');
    expect(request.request.body.beneficiario).toEqual({ tipoDocumento: 'CE', numeroDocumento: '4471203' });
    request.flush({
      id: 'RT-2026-0000992',
      estado: 'VIGENTE',
      codigo: '483920',
      cuenta: 'XXXXXX5581',
      monto: 40000,
      beneficiario: { tipoDocumento: 'CE', numeroDocumento: 'XXX1203' },
      creadaEn: '2026-12-15T15:00:00Z',
      expiraEn: '2026-12-15T15:30:00Z',
      saldoDisponible: 1410000,
      cupoDisponibleHoy: 960000
    });
    fixture.detectChanges();
    http.expectOne((item) => item.method === 'GET').flush(listResponse);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('XXX1203');
  });

  it('does not send another person order with an invalid document', () => {
    const component = fixture.componentInstance;
    component.form.controls.beneficiario.setValue('other');
    component.form.controls.tipoDocumento.setValue('CE');
    component.form.controls.numeroDocumento.setValue('12');
    component.form.controls.monto.setValue(40000);
    component.submit();
    fixture.detectChanges();
    expect(component.documentError()).toContain('extranjería');
    http.expectNone((item) => item.method === 'POST');
  });

  it('does not retry creation after a gateway timeout', () => {
    const component = fixture.componentInstance;
    component.form.controls.monto.setValue(40000);
    component.submit();
    const request = http.expectOne((item) => item.method === 'POST');
    request.flush('gateway', { status: 504, statusText: 'Gateway Timeout' });
    fixture.detectChanges();
    http.expectOne((item) => item.method === 'GET').flush(listResponse);
    http.expectNone((item) => item.method === 'POST');
    expect(component.networkNotice).toContain('Revisa la lista');
    expect(component.created).toBeNull();
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });

  it('requests the next page with the returned cursor', () => {
    const component = fixture.componentInstance;
    component.refresh();
    http.expectOne((item) => item.method === 'GET').flush({ ...listResponse, siguiente: 'cursor-1' });
    fixture.detectChanges();
    component.nextPage();
    const request = http.expectOne((item) => item.method === 'GET');
    expect(request.request.params.get('cursor')).toBe('cursor-1');
    request.flush({
      ...listResponse,
      siguiente: null,
      ordenes: [{ ...listResponse.ordenes[0], id: 'RT-2026-0000986', estado: 'ANULADA' }]
    });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('RT-2026-0000986');
    expect(component.page).toBe(2);
  });

  it('cancels the previous list request when the account changes', () => {
    const component = fixture.componentInstance;
    component.refresh();
    const first = http.expectOne((item) => item.params.get('cuenta') === '2310045581');
    component.form.controls.cuenta.setValue('2310045599');
    expect(first.cancelled).toBeTrue();
    const second = http.expectOne((item) => item.params.get('cuenta') === '2310045599');
    second.flush({
      resumen: { saldoDisponible: 9300000, cupoDisponibleHoy: 2000000, ordenesVigentes: 0 },
      ordenes: [],
      siguiente: null
    });
    fixture.detectChanges();
    expect(component.summary?.saldoDisponible).toBe(9300000);
    expect(fixture.nativeElement.textContent).toContain('XXXXXX5599');
    expect(fixture.nativeElement.textContent).not.toContain('2310045581');
  });

  it('moves focus to the amount when the keyboard submits an empty form', () => {
    const component = fixture.componentInstance;
    component.submit();
    fixture.detectChanges();
    expect(document.activeElement).toBe(component['amountInput']?.nativeElement ?? fixture.nativeElement.querySelector('#monto'));
    expect(fixture.nativeElement.querySelector('#monto-error')?.textContent).toContain('obligatorio');
  });

  it('keeps the skip link pointed at the account field', () => {
    const skip = fixture.nativeElement.querySelector('a[href="#cuenta"]') as HTMLAnchorElement | null;
    expect(skip?.textContent).toContain('Saltar al formulario');
    expect(fixture.nativeElement.querySelector('#cuenta')).not.toBeNull();
  });

  it('has no serious accessibility violations', async () => {
    const results = await axe.run(fixture.nativeElement);
    const serious = results.violations.filter((violation) => violation.impact === 'serious' || violation.impact === 'critical');
    expect(serious).withContext(JSON.stringify(serious, null, 2)).toEqual([]);
  });
});
