"""Reads the app's rating from its public Play page into rating.json. Run before build.py, about once a month."""
import datetime, json, os, re, urllib.request

URL = 'https://play.google.com/store/apps/details?id=com.Quran.Tajweed&hl=en&gl=US'
page = urllib.request.urlopen(urllib.request.Request(URL, headers={'User-Agent': 'Mozilla/5.0'}), timeout=30).read().decode()
data = next(d for d in map(json.loads, re.findall(r'ld\+json"[^>]*>(.*?)</script>', page, re.S)) if 'aggregateRating' in d)['aggregateRating']
out = {'value': round(float(data['ratingValue']), 1), 'count': int(data['ratingCount']), 'read': datetime.date.today().isoformat()}
json.dump(out, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'rating.json'), 'w'))
print(out)
