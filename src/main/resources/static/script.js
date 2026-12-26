const $ = id => document.getElementById(id);

function say(text, isError = false) {
  $('msg').textContent = text;
  $('msg').className = isError ? 'error' : '';
}

async function run(to) {
  say('');
  $('output').value = '';
  try {
    const res = await fetch('/api/convert', {
      method: 'POST',
      headers: {'Content-Type': 'application/json'},
      body: JSON.stringify({input: $('input').value, from: $('from').value, to, xsd: $('xsd').value})
    });
    const data = await res.json();
    if (!res.ok) say(data.error, true);
    else if (to === 'check') say(data.output);
    else {
      $('output').value = data.output;
      say('Converted.');
    }
  } catch (e) {
    say('Cannot reach the server. Check that the app is running.', true);
  }
}

async function openFile(event, target) {
  const file = event.target.files[0];
  if (!file) return;
  $(target).value = await file.text();
  if (target === 'input') {
    const ext = file.name.split('.').pop().toLowerCase();
    const format = ext === 'yml' ? 'yaml' : ext;
    if (['xml', 'json', 'yaml'].includes(format)) $('from').value = format;
  }
  say('Opened ' + file.name);
  event.target.value = '';
}

$('file').onchange = e => openFile(e, 'input');
$('xsdFile').onchange = e => openFile(e, 'xsd');
$('convert').onclick = () => run($('to').value);
$('check').onclick = () => run('check');
$('swap').onclick = () => {
  [$('from').value, $('to').value] = [$('to').value, $('from').value];
  [$('input').value, $('output').value] = [$('output').value, $('input').value];
};
$('clear').onclick = () => {
  $('input').value = $('output').value = $('xsd').value = '';
  say('');
};
$('copy').onclick = async () => {
  try {
    await navigator.clipboard.writeText($('output').value);
    say('Copied.');
  } catch (e) {
    say('Copy failed. Select the text and copy it by hand.', true);
  }
};
$('download').onclick = () => {
  if (!$('output').value) return say('Nothing to download yet.', true);
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([$('output').value]));
  a.download = 'result.' + $('to').value;
  a.click();
  URL.revokeObjectURL(a.href);
};
