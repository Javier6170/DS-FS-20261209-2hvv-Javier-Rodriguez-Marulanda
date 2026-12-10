import { AbstractControl, ValidationErrors } from '@angular/forms';

export function amountValidator(control: AbstractControl): ValidationErrors | null {
  const value = control.value;
  if (value === null || value === undefined || value === '') {
    return { required: true };
  }
  const amount = Number(value);
  if (!Number.isInteger(amount)) {
    return { integer: true };
  }
  if (amount < 20000 || amount > 2000000) {
    return { range: true };
  }
  if (amount % 10000 !== 0 || amount === 30000) {
    return { bills: true };
  }
  return null;
}

export function documentValidator(type: string, number: string): string | null {
  if (!/^\d+$/.test(number)) {
    return 'El número de documento solo admite dígitos';
  }
  if (type === 'CC' && (number.length < 6 || number.length > 10)) {
    return 'La cédula de ciudadanía debe tener entre 6 y 10 dígitos';
  }
  if (type === 'CE' && (number.length < 6 || number.length > 7)) {
    return 'La cédula de extranjería debe tener entre 6 y 7 dígitos';
  }
  if (type !== 'CC' && type !== 'CE') {
    return 'El tipo de documento debe ser CC o CE';
  }
  return null;
}

export function formatColombia(iso: string | null): string {
  if (!iso) {
    return '—';
  }
  return new Intl.DateTimeFormat('es-CO', {
    timeZone: 'America/Bogota',
    dateStyle: 'short',
    timeStyle: 'medium'
  }).format(new Date(iso)) + ' COT';
}

export function formatMoney(value: number): string {
  return new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0
  }).format(value);
}
