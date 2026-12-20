from pathlib import Path
import json

root = Path(__file__).parent / 'app/assets'
data = json.loads((root / 'strings-en.json').read_text())
encode = json.dumps(data, ensure_ascii=False, separators=(',', ':'))
(root / 'i18n.js').write_text("'use strict';\nconst CampusEnglish="+encode+";\n" + (root/'i18n-runtime.js').read_text())
