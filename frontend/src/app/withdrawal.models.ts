export interface Beneficiary {
  tipoDocumento: string;
  numeroDocumento: string;
}

export interface WithdrawalSummary {
  saldoDisponible: number;
  cupoDisponibleHoy: number;
  ordenesVigentes: number;
}

export interface WithdrawalItem {
  id: string;
  estado: string;
  monto: number;
  beneficiario: Beneficiary;
  creadaEn: string;
  expiraEn: string;
  cobradaEn: string | null;
}

export interface WithdrawalListResponse {
  resumen: WithdrawalSummary;
  ordenes: WithdrawalItem[];
  siguiente: string | null;
}

export interface WithdrawalCreatedResponse {
  id: string;
  estado: string;
  codigo: string;
  cuenta: string;
  monto: number;
  beneficiario: Beneficiary;
  creadaEn: string;
  expiraEn: string;
  saldoDisponible: number;
  cupoDisponibleHoy: number;
}

export interface FieldIssue {
  campo: string;
  mensaje: string;
}

export interface ApiError {
  codigo: string;
  mensaje: string;
  campos?: FieldIssue[];
}

export interface SessionAccount {
  numero: string;
  etiqueta: string;
}

export const SESSION = {
  clienteId: 'P-4101',
  tipoDocumento: 'CC',
  numeroDocumento: '79845120',
  cuentas: [
    { numero: '2310045581', etiqueta: 'Ahorros 2310045581' },
    { numero: '2310045599', etiqueta: 'Corriente 2310045599' }
  ] as SessionAccount[]
};
