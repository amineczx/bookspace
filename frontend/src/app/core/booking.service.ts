import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Booking, BookingInput, BookingStatus, CalendarEntry } from './models';
import { roomNow } from './time';

export interface BookingFilter {
  roomId?: number | null;
  date?: string;
  status?: BookingStatus | '';
}

/** Mirrors the server rule: staff cancel anything, users at least one hour before the start. */
export function canCancel(booking: Booking, staff: boolean, now = new Date()): boolean {
  if (booking.status === 'CANCELLED') {
    return false;
  }
  return staff || roomNow(new Date(now.getTime() + 60 * 60 * 1000)) <= booking.start;
}

@Injectable({ providedIn: 'root' })
export class BookingService {
  private readonly http = inject(HttpClient);

  create(booking: BookingInput): Observable<Booking> {
    return this.http.post<Booking>('/api/bookings', booking);
  }

  mine(): Observable<Booking[]> {
    return this.http.get<Booking[]>('/api/bookings/me');
  }

  search(filter: BookingFilter = {}): Observable<Booking[]> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filter)) {
      if (value) {
        params = params.set(key, value);
      }
    }
    return this.http.get<Booking[]>('/api/bookings', { params });
  }

  calendar(from: string, to: string): Observable<CalendarEntry[]> {
    return this.http.get<CalendarEntry[]>('/api/bookings/calendar', { params: { from, to } });
  }

  cancel(id: number): Observable<Booking> {
    return this.http.patch<Booking>(`/api/bookings/${id}/cancel`, null);
  }
}
