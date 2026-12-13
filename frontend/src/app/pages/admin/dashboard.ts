import { DatePipe, formatDate } from '@angular/common';
import { Component, LOCALE_ID, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatCardModule } from '@angular/material/card';
import {
  BarController,
  BarElement,
  CategoryScale,
  Chart,
  ChartConfiguration,
  LinearScale,
  Tooltip,
} from 'chart.js';
import { BaseChartDirective } from 'ng2-charts';

import { RealtimeService } from '../../core/realtime.service';
import { StatsService } from '../../core/stats.service';

Chart.register(BarController, BarElement, CategoryScale, LinearScale, Tooltip);

/** One measure per chart, so one hue and no legend: the title names the series. */
const SERIES = '#2a78d6';
const GRID = '#e1e0d9';

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, MatCardModule, BaseChartDirective],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard {
  private readonly locale = inject(LOCALE_ID);
  private readonly service = inject(StatsService);

  protected readonly stats = toSignal(
    inject(RealtimeService).live('/topic/bookings', () => this.service.get()),
  );

  protected readonly totals = computed(() => {
    const stats = this.stats();
    if (!stats) {
      return null;
    }
    const rates = stats.occupancy.map((room) => room.rate);
    return {
      bookings: stats.bookingsPerDay.reduce((sum, day) => sum + day.count, 0),
      occupancy: rates.reduce((sum, rate) => sum + rate, 0) / (rates.length || 1),
    };
  });

  protected readonly occupancy = computed<ChartConfiguration<'bar'>['data']>(() => ({
    labels: this.stats()?.occupancy.map((room) => room.roomName) ?? [],
    datasets: [this.dataset('Occupation (%)', this.stats()?.occupancy.map((r) => r.rate) ?? [])],
  }));

  protected readonly perDay = computed<ChartConfiguration<'bar'>['data']>(() => ({
    labels: this.stats()?.bookingsPerDay.map((d) => formatDate(d.date, 'EEE d', this.locale)) ?? [],
    datasets: [
      this.dataset('Réservations', this.stats()?.bookingsPerDay.map((d) => d.count) ?? []),
    ],
  }));

  protected readonly occupancyOptions: ChartConfiguration<'bar'>['options'] = {
    indexAxis: 'y',
    maintainAspectRatio: false,
    scales: { x: { beginAtZero: true, grid: { color: GRID } }, y: { grid: { display: false } } },
  };

  protected readonly perDayOptions: ChartConfiguration<'bar'>['options'] = {
    maintainAspectRatio: false,
    scales: {
      x: { grid: { display: false } },
      y: { beginAtZero: true, ticks: { precision: 0 }, grid: { color: GRID } },
    },
  };

  private dataset(label: string, data: number[]) {
    return { label, data, backgroundColor: SERIES, borderRadius: 4, maxBarThickness: 24 };
  }
}
