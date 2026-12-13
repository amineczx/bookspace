import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { BookingService, canCancel } from './booking.service';
import { Booking } from './models';

describe('BookingService', () => {
  let service: BookingService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(BookingService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('posts a new booking', () => {
    const input = {
      roomId: 1,
      title: 'Demo',
      start: '2027-01-04T10:00:00',
      end: '2027-01-04T11:00:00',
      participants: 2,
    };
    service.create(input).subscribe();

    const request = http.expectOne('/api/bookings');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(input);
    request.flush({});
  });

  it('only sends the filters that are set', () => {
    service.search({ roomId: 3, date: '', status: 'CANCELLED' }).subscribe();

    http.expectOne('/api/bookings?roomId=3&status=CANCELLED').flush([]);
  });

  it('lets a user cancel until one hour before the start', () => {
    // 09:00 UTC is 10:00 in Casablanca (UTC+1).
    const now = new Date('2027-01-04T09:00:00Z');
    const booking = { status: 'CONFIRMED', start: '2027-01-04T11:00:00' } as Booking;

    expect(canCancel(booking, false, now)).toBe(true);
    expect(canCancel({ ...booking, start: '2027-01-04T10:30:00' }, false, now)).toBe(false);
    expect(canCancel({ ...booking, start: '2027-01-04T10:30:00' }, true, now)).toBe(true);
    expect(canCancel({ ...booking, status: 'CANCELLED' }, true, now)).toBe(false);
  });
});
