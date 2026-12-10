import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, timeout } from 'rxjs';
import { SESSION, WithdrawalCreatedResponse, WithdrawalListResponse } from './withdrawal.models';

@Injectable({ providedIn: 'root' })
export class WithdrawalService {
  private readonly http = inject(HttpClient);
  private readonly headers = new HttpHeaders({ 'X-Cliente-Id': SESSION.clienteId });

  list(account: string, cursor?: string | null): Observable<WithdrawalListResponse> {
    let params = new HttpParams().set('cuenta', account);
    if (cursor) {
      params = params.set('cursor', cursor);
    }
    return this.http.get<WithdrawalListResponse>('/v1/retiros', { headers: this.headers, params });
  }

  create(payload: {
    cuenta: string;
    monto: number;
    beneficiario: { tipoDocumento: string; numeroDocumento: string };
  }): Observable<WithdrawalCreatedResponse> {
    return this.http.post<WithdrawalCreatedResponse>('/v1/retiros', payload, { headers: this.headers }).pipe(
      timeout(8000)
    );
  }
}
