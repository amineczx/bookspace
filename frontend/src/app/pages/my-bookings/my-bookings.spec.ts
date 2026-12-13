import { registerLocaleData } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import localeFr from '@angular/common/locales/fr';
import { LOCALE_ID, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { AuthService } from '../../auth/auth.service';
import { BookingService } from '../../core/booking.service';
import { ConfirmService } from '../../core/confirm.service';
import { NotifyService } from '../../core/notify.service';
import { RealtimeService } from '../../core/realtime.service';
import { MyBookings } from './my-bookings';

registerLocaleData(localeFr);

const booking = (id: number, title: string, year: number) => ({
  id,
  title,
  roomName: 'Atlas',
  status: 'CONFIRMED',
  participants: 2,
  start: `${year}-01-04T10:00:00`,
  end: `${year}-01-04T11:00:00`,
});

describe('MyBookings', () => {
  const conflict = new HttpErrorResponse({ status: 409 });
  const bookings = {
    mine: () => of([booking(1, 'Ancienne', 2000), booking(2, 'Future', 2099)]),
    cancel: vi.fn(() => throwError(() => conflict)),
  };
  const notify = { info: vi.fn(), error: vi.fn() };

  it('offers to cancel upcoming bookings only, and reports a refusal', async () => {
    TestBed.configureTestingModule({
      providers: [
        { provide: LOCALE_ID, useValue: 'fr' },
        { provide: BookingService, useValue: bookings },
        { provide: NotifyService, useValue: notify },
        { provide: ConfirmService, useValue: { ask: () => of(true) } },
        { provide: AuthService, useValue: { isStaff: signal(false) } },
        {
          provide: RealtimeService,
          useValue: { live: (_: string, fetch: () => unknown) => fetch() },
        },
      ],
    });
    const fixture = TestBed.createComponent(MyBookings);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    const buttons = page.querySelectorAll('button');
    expect(page.textContent).toContain('Ancienne');
    expect(buttons.length).toBe(1);

    buttons[0].click();

    expect(bookings.cancel).toHaveBeenCalledWith(2);
    expect(notify.error).toHaveBeenCalledWith(conflict);
  });
});
