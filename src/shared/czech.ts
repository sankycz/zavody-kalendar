/** "1 nadcházející závod", "3 nadcházející závody", "142 nadcházejících závodů". */
export function upcomingRaces(n: number): string {
  if (n === 1) return "1 nadcházející závod";
  if (n >= 2 && n <= 4) return `${n} nadcházející závody`;
  return `${n} nadcházejících závodů`;
}
