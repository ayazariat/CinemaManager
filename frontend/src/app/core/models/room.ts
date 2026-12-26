export interface Room {
  id: number;
  name: string;
  numberOfRows: number;
  seatsPerRow: number;
  capacity: number;
}

export interface RoomPayload { name: string; numberOfRows: number; seatsPerRow: number; }
