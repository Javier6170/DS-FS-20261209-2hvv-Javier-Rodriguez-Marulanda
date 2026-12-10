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
    component.hideCode();
    fixture.detectChanges();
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
  });

  it('has no serious accessibility violations', async () => {
    const results = await axe.run(fixture.nativeElement);
    const serious = results.violations.filter((violation) => violation.impact === 'serious' || violation.impact === 'critical');
    expect(serious).withContext(JSON.stringify(serious, null, 2)).toEqual([]);
  });
});
