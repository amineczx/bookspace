import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Availability, Equipment, Room, RoomInput } from './models';

export interface RoomFilter {
  minCapacity?: number | null;
  equipment?: Equipment[];
  from?: string;
  to?: string;
}

@Injectable({ providedIn: 'root' })
export class RoomService {
  private readonly http = inject(HttpClient);

  list(filter: RoomFilter = {}): Observable<Room[]> {
    let params = new HttpParams();
    if (filter.minCapacity) {
      params = params.set('minCapacity', filter.minCapacity);
    }
    for (const equipment of filter.equipment ?? []) {
      params = params.append('equipment', equipment);
    }
    if (filter.from && filter.to) {
      params = params.set('from', filter.from).set('to', filter.to);
    }
    return this.http.get<Room[]>('/api/rooms', { params });
  }

  get(id: number): Observable<Room> {
    return this.http.get<Room>(`/api/rooms/${id}`);
  }

  availability(id: number, date: string): Observable<Availability> {
    return this.http.get<Availability>(`/api/rooms/${id}/availability`, { params: { date } });
  }

  save(room: RoomInput, id?: number): Observable<Room> {
    return id
      ? this.http.put<Room>(`/api/rooms/${id}`, room)
      : this.http.post<Room>('/api/rooms', room);
  }

  deactivate(id: number): Observable<void> {
    return this.http.delete<void>(`/api/rooms/${id}`);
  }
}
