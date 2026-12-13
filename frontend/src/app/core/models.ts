export const EQUIPMENT = [
  'PROJECTOR',
  'VIDEO_CONFERENCE',
  'WHITEBOARD',
  'SCREEN',
  'SPEAKERS',
] as const;
export type Equipment = (typeof EQUIPMENT)[number];

export const EQUIPMENT_LABELS: Record<Equipment, string> = {
  PROJECTOR: 'Projecteur',
  VIDEO_CONFERENCE: 'Visioconférence',
  WHITEBOARD: 'Tableau blanc',
  SCREEN: 'Écran',
  SPEAKERS: 'Haut-parleurs',
};

export interface Room {
  id: number;
  name: string;
  description: string | null;
  capacity: number;
  floor: number;
  equipment: Equipment[];
  active: boolean;
}

export type RoomInput = Omit<Room, 'id'>;

export type BookingStatus = 'CONFIRMED' | 'CANCELLED' | 'PENDING';

export const STATUS_LABELS: Record<BookingStatus, string> = {
  CONFIRMED: 'Confirmée',
  CANCELLED: 'Annulée',
  PENDING: 'En attente',
};

export interface Booking {
  id: number;
  roomId: number;
  roomName: string;
  userId: number;
  userName: string;
  title: string;
  start: string;
  end: string;
  participants: number;
  status: BookingStatus;
}

export interface BookingInput {
  roomId: number;
  title: string;
  start: string;
  end: string;
  participants: number;
}

export interface CalendarEntry {
  id: number;
  roomId: number;
  roomName: string;
  start: string;
  end: string;
  title: string | null;
  userName: string | null;
  mine: boolean;
}

export interface Slot {
  start: string;
  end: string;
  available: boolean;
}

export interface Availability {
  roomId: number;
  date: string;
  slots: Slot[];
}

export interface Stats {
  from: string;
  to: string;
  occupancy: { roomId: number; roomName: string; rate: number }[];
  bookingsPerDay: { date: string; count: number }[];
  topRooms: { roomId: number; roomName: string; count: number }[];
  cancellations: number;
}
