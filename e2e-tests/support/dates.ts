// Date helpers for filling date inputs and checking dates shown in the app.

// The date `days` days from today, as YYYY-MM-DD (the value format of <input type="date">).
export function isoDateFromToday(days: number): string {
  const date = new Date();
  date.setUTCDate(date.getUTCDate() + days);
  return date.toISOString().slice(0, 10);
}

// The app shows dates in Finnish format (DD.MM.YYYY) in every language.
export function displayDate(isoDate: string): string {
  const [year, month, day] = isoDate.split("-");
  return `${day}.${month}.${year}`;
}
