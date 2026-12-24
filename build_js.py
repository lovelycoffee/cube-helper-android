"""Export the small Java integer/array solver as ES5 for AutoJs6."""
from pathlib import Path
import re
root = Path(__file__).resolve().parent
source = (root/'src/cn/local/cube/Board.java').read_text()
body = source[source.index('    // 位置'):source.rindex('}')].strip('\n')
body = re.sub(r'^    ', '', body, flags=re.M)
body = re.sub(r'static (?:int(?:\[\])?|void|boolean) (\w+)\(([^)]*)\)',
              lambda m: 'function '+m[1]+'('+', '.join(a.split()[-1] for a in m[2].split(',') if a.strip())+')', body)
body = re.sub(r'\b(?:int(?:\[\])?|boolean|double) ', 'var ', body)
body = body.replace('(int)Math.floor', 'Math.floor')
body = re.sub(r'new int\[\]\{(.*?)\}', r'[\1]', body)
body = re.sub(r'new int\[(\d+)\]', r'new Array(\1)', body)
template = (root/'autojs.in').read_text()
(root/'Cube.js').write_text(template.replace('// CORE',body))
