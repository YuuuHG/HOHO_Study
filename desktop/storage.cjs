const fs = require('node:fs');
const path = require('node:path');

class Storage {
  constructor(directory) {
    this.directory = directory;
    fs.mkdirSync(directory, { recursive: true });
    this.file = path.join(directory, 'hoho.json');
    this.backup = path.join(directory, 'hoho.previous.json');
  }
  read() {
    if (!fs.existsSync(this.file)) return null;
    // A damaged record must never silently be replaced by an empty question bank.
    return JSON.parse(fs.readFileSync(this.file, 'utf8'));
  }
  write(value) {
    const temporary = this.file + '.tmp';
    const fd = fs.openSync(temporary, 'w');
    try { fs.writeFileSync(fd, JSON.stringify(value, null, 2), 'utf8'); fs.fsyncSync(fd); }
    finally { fs.closeSync(fd); }
    if (fs.existsSync(this.file)) fs.copyFileSync(this.file, this.backup);
    fs.renameSync(temporary, this.file);
  }
}
module.exports = { Storage };
