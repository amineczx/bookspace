/** Booking times are local times of the rooms, whatever the timezone of the browser. */
const ROOM_ZONE = 'Africa/Casablanca';

const FORMAT = new Intl.DateTimeFormat('sv-SE', {
  timeZone: ROOM_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
});

/** "YYYY-MM-DDTHH:mm:ss", comparable as a string with the dates of the API. */
export function roomNow(instant = new Date()): string {
  return FORMAT.format(instant).replace(' ', 'T');
}

export function today(): string {
  return roomNow().slice(0, 10);
}

export function addDays(date: string, days: number): string {
  const result = new Date(`${date}T00:00:00Z`);
  result.setUTCDate(result.getUTCDate() + days);
  return result.toISOString().slice(0, 10);
}

export function mondayOf(date: string): string {
  const day = new Date(`${date}T00:00:00Z`).getUTCDay();
  return addDays(date, -((day + 6) % 7));
}

/** Minutes since midnight of "HH:mm" or "HH:mm:ss". */
export function minutesOf(time: string): number {
  const [hours, minutes] = time.split(':').map(Number);
  return hours * 60 + minutes;
}

export function timeOf(minutes: number): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${pad(Math.floor(minutes / 60))}:${pad(minutes % 60)}`;
}
