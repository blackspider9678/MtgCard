"""Prepare actual Scryfall metadata for the supplied deck export (cached in ignored run/)."""
import json
from pathlib import Path
import re
import sys
import time
import urllib.request

source = Path(sys.argv[1])
rows = []
for line in source.read_text(encoding='utf-8-sig').splitlines():
    match = re.fullmatch(r'(\d+) (.+) \(([^)]+)\) (\S+)', line)
    if not match:
        raise ValueError(f'Invalid deck row: {line!r}')
    rows.append(dict(count=int(match[1]), name=match[2], set=match[3], collector_number=match[4]))
cards = []
for offset in range(0, len(rows), 75):
    identifiers = [{key: row[key] for key in ('set', 'collector_number')} for row in rows[offset:offset + 75]]
    request = urllib.request.Request(
        'https://api.scryfall.com/cards/collection',
        data=json.dumps({'identifiers': identifiers}).encode(),
        headers={'Content-Type': 'application/json', 'Accept': 'application/json', 'User-Agent': 'MtgCard-DeckboxRegression/1.0'},
    )
    with urllib.request.urlopen(request, timeout=25) as response:
        result = json.load(response)
    if result.get('not_found'):
        raise ValueError(result['not_found'])
    cards.extend(result['data'])
    time.sleep(0.25)
run = Path(__file__).resolve().parent / 'run'
run.mkdir(exist_ok=True)
(run / 'deck-cards.json').write_text(json.dumps({'rows': rows, 'cards': cards}), encoding='utf-8')
print(f'Prepared {len(rows)} printings, {sum(row["count"] for row in rows)} cards')
