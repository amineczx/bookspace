import { CalendarEntry } from '../../core/models';
import { minutesOf } from '../../core/time';

const OPENING = 8 * 60;
const DAY_MINUTES = 12 * 60;

export interface Block {
  entry: CalendarEntry;
  /** Position in percent of the day column. */
  top: number;
  height: number;
  left: number;
  width: number;
}

/** Places the entries of one day, sorted by start; overlapping ones share the width. */
export function layoutDay(entries: CalendarEntry[]): Block[] {
  const blocks: Block[] = [];
  let group: { entry: CalendarEntry; lane: number }[] = [];
  let laneEnds: string[] = [];
  let groupEnd = '';

  const flush = () => {
    for (const { entry, lane } of group) {
      const start = Math.max(minutesOf(entry.start.slice(11)) - OPENING, 0);
      const end = Math.min(minutesOf(entry.end.slice(11)) - OPENING, DAY_MINUTES);
      blocks.push({
        entry,
        top: (100 * start) / DAY_MINUTES,
        height: (100 * Math.max(end - start, 30)) / DAY_MINUTES,
        left: (100 * lane) / laneEnds.length,
        width: 100 / laneEnds.length,
      });
    }
    group = [];
    laneEnds = [];
  };

  for (const entry of entries) {
    if (entry.start >= groupEnd) {
      flush();
    }
    let lane = laneEnds.findIndex((end) => end <= entry.start);
    if (lane < 0) {
      lane = laneEnds.length;
    }
    laneEnds[lane] = entry.end;
    group.push({ entry, lane });
    groupEnd = entry.end > groupEnd ? entry.end : groupEnd;
  }
  flush();
  return blocks;
}
