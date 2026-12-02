const $ = (sel) => document.querySelector(sel);
const $$ = (sel) => Array.from(document.querySelectorAll(sel));

let passengerCount = 0;

// ---- tabs ----
function initTabs() {
  $$('.tab').forEach(btn => {
    btn.addEventListener('click', () => {
      $$('.tab').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      $$('.panel').forEach(p => p.classList.remove('active'));
      $('#tab-' + btn.dataset.tab).classList.add('active');
      if (btn.dataset.tab === 'trains') loadAllTrains();
      if (btn.dataset.tab === 'book') { loadBookTrains(); }
      if (btn.dataset.tab === 'history') loadHistory();
    });
  });
}

// ---- fetch helpers ----
async function fetchJson(url, opts) {
  const res = await fetch(url, opts);
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch (e) { data = { raw: text }; }
  if (!res.ok) {
    const msg = (data && data.message) ? data.message : ('Request failed: ' + res.status);
    throw new Error(msg);
  }
  return data;
}

function toast(msg, type) {
  const t = $('#toast');
  t.textContent = msg;
  t.className = 'toast show ' + (type || '');
  clearTimeout(t._timer);
  t._timer = setTimeout(() => t.classList.remove('show'), 3200);
}

// ---- train rendering ----
function trainCard(t) {
  const pct = t.totalSeats > 0 ? Math.round((t.availableSeats / t.totalSeats) * 100) : 0;
  const seatLabel = t.availableSeats === 0 ? 'FULL' : `${t.availableSeats} / ${t.totalSeats}`;
  return `
    <div class="train-card">
      <div class="train-top">
        <div>
          <div class="train-id"><span class="train-no">${esc(t.trainNumber)}</span><span class="train-name">${esc(t.trainName)}</span></div>
          <div class="train-route">${esc(t.source)}<span class="route-arrow">→</span>${esc(t.destination)}</div>
        </div>
        <div class="availability">
          <div class="availability-label">Seats left <strong>${seatLabel}</strong></div>
          <div class="avail-bar">
          <div class="avail-fill" style="width:${pct}%"></div>
          </div>
        </div>
      </div>
      <div class="train-meta">
        <span>Departs <strong>${esc(t.departureTime)}</strong></span>
        <span>Arrives <strong>${esc(t.arrivalTime)}</strong></span>
        <span>Waiting list <strong>${t.waitingListSize}</strong></span>
        <span class="fare">FROM ₹${Number(t.baseFare).toFixed(0)}</span>
      </div>
    </div>
  `;
}

function renderTrains(list, container) {
  if (!list || list.length === 0) {
    container.innerHTML = '<div class="empty">No trains found.</div>';
    return;
  }
  container.innerHTML = list.map(trainCard).join('');
}

// ---- search ----
async function doSearch() {
  const src = $('#src').value.trim();
  const dst = $('#dst').value.trim();
  const kw = $('#kw').value.trim();
  const params = new URLSearchParams();
  if (src && dst) { params.set('source', src); params.set('destination', dst); }
  else if (kw) { params.set('keyword', kw); }
  try {
    const trains = await fetchJson('/api/trains' + (params.toString() ? '?' + params : ''));
    renderTrains(trains, $('#searchResults'));
  } catch (e) {
    toast(e.message, 'error');
  }
}

async function loadAllTrains() {
  try {
    const trains = await fetchJson('/api/trains');
    renderTrains(trains, $('#allTrains'));
  } catch (e) {
    toast(e.message, 'error');
  }
}

// ---- book ----
async function loadBookTrains() {
  try {
    const trains = await fetchJson('/api/trains');
    const sel = $('#bookTrain');
    const prev = sel.value;
    sel.innerHTML = trains.map(t => `<option value="${esc(t.trainNumber)}">${esc(t.trainNumber)} — ${esc(t.trainName)} (${esc(t.source)} → ${esc(t.destination)})</option>`).join('');
    if (prev) sel.value = prev;
    updateTrainInfo();
  } catch (e) {
    toast(e.message, 'error');
  }
}

async function updateTrainInfo() {
  const tn = $('#bookTrain').value;
  if (!tn) return;
  try {
    const t = await fetchJson('/api/trains/' + encodeURIComponent(tn));
    $('#trainInfo').innerHTML = `Seats available: <strong>${t.availableSeats}/${t.totalSeats}</strong> &nbsp;·&nbsp; Fare from <strong>₹${Number(t.baseFare).toFixed(2)}</strong> &nbsp;·&nbsp; Waiting list <strong>${t.waitingListSize}</strong>`;
  } catch (e) {}
}

function addPassenger() {
  passengerCount++;
  const id = passengerCount;
  const row = document.createElement('div');
  row.className = 'passenger-row';
  row.dataset.id = id;
  row.innerHTML = `
    <div class="field"><label>Name</label><input type="text" class="p-name" placeholder="Full name" /></div>
    <div class="field"><label>Age</label><input type="number" class="p-age" min="1" max="120" value="30" /></div>
    <div class="field"><label>Gender</label>
      <select class="p-gender">
        <option value="M">Male</option>
        <option value="F">Female</option>
        <option value="O">Other</option>
      </select>
    </div>
    <div class="field"><label>Berth preference</label>
      <select class="p-berth">
        <option value="1">Lower</option>
        <option value="2">Middle</option>
        <option value="3">Upper</option>
        <option value="4">Side Lower</option>
        <option value="5">Side Upper</option>
        <option value="6">Any / No pref</option>
      </select>
    </div>
    <button class="remove-btn" onclick="this.parentElement.remove()">✕</button>
  `;
  $('#passengerList').appendChild(row);
}

async function submitBooking() {
  const trainNumber = $('#bookTrain').value;
  const rows = $$('.passenger-row');
  if (rows.length === 0) { toast('Add at least one passenger.', 'error'); return; }
  const passengers = [];
  for (const row of rows) {
    const name = row.querySelector('.p-name').value.trim();
    const age = parseInt(row.querySelector('.p-age').value, 10);
    const gender = row.querySelector('.p-gender').value;
    const berth = parseInt(row.querySelector('.p-berth').value, 10);
    if (!name) { toast('Passenger name is required.', 'error'); return; }
    if (!age || age < 1 || age > 120) { toast('Invalid age.', 'error'); return; }
    passengers.push({ name, age, gender, berth });
  }
  try {
    const result = await fetchJson('/api/book', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ trainNumber, passengers })
    });
    $('#bookResult').innerHTML = ticketCard(result.ticket, result.message, result.success);
    toast(result.message, result.success ? 'success' : 'error');
    if (result.success) {
      $('#passengerList').innerHTML = '';
      passengerCount = 0;
      addPassenger();
      updateTrainInfo();
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

// ---- cancel ----
async function doCancel() {
  const pnr = $('#cancelPnr').value.trim();
  if (!pnr) { toast('Enter a PNR.', 'error'); return; }
  try {
    const result = await fetchJson('/api/cancel', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ pnr })
    });
    let html = ticketCard(result.ticket, result.message, result.success);
    if (result.promotedPNRs && result.promotedPNRs.length) {
      html += `<div class="card"><strong>Auto-promoted:</strong> ${result.promotedPNRs.map(esc).join(', ')}</div>`;
    }
    $('#cancelResult').innerHTML = html;
    toast(result.message, result.success ? 'success' : 'error');
  } catch (e) {
    toast(e.message, 'error');
  }
}

// ---- lookup ----
async function doLookup() {
  const pnr = $('#lookupPnr').value.trim();
  if (!pnr) { toast('Enter a PNR.', 'error'); return; }
  try {
    const t = await fetchJson('/api/tickets/' + encodeURIComponent(pnr));
    $('#lookupResult').innerHTML = ticketCard(t, 'Ticket found.', true);
  } catch (e) {
    $('#lookupResult').innerHTML = `<div class="empty">${esc(e.message)}</div>`;
    toast(e.message, 'error');
  }
}

// ---- history ----
async function loadHistory() {
  try {
    const tickets = await fetchJson('/api/tickets');
    if (!tickets.length) {
      $('#historyResult').innerHTML = '<div class="empty">No bookings yet.</div>';
      return;
    }
    const rows = tickets.map(t => `
      <tr>
        <td><strong>${esc(t.pnr)}</strong></td>
        <td>${esc(t.train.trainNumber)}</td>
        <td>${esc(t.train.source)} → ${esc(t.train.destination)}</td>
        <td><span class="status-badge status-${esc(t.status)}">${esc(t.statusDisplay)}</span></td>
        <td>${t.passengers.length}</td>
        <td>₹${Number(t.totalFare).toFixed(2)}</td>
        <td>${esc(t.bookingTime)}</td>
      </tr>
    `).join('');
    $('#historyResult').innerHTML = `
      <div class="card" style="overflow:auto">
        <table class="history-table">
          <thead><tr><th>PNR</th><th>Train</th><th>Route</th><th>Status</th><th>Pax</th><th>Fare</th><th>Booked At</th></tr></thead>
          <tbody>${rows}</tbody>
        </table>
      </div>
    `;
  } catch (e) {
    toast(e.message, 'error');
  }
}

// ---- ticket card ----
function ticketCard(t, message, success) {
  if (!t) {
    return `<div class="card"><div class="${success ? 'status-Confirmed' : 'status-Cancelled'} status-badge">${success ? 'OK' : 'FAIL'}</div><p style="margin-top:10px">${esc(message || '')}</p></div>`;
  }
  const paxRows = t.passengers.map(p => `
    <tr>
      <td>${esc(p.name)}</td>
      <td>${p.age}</td>
      <td>${esc(p.gender)}</td>
      <td>${esc(p.type)}</td>
      <td>${esc(p.preference)}</td>
      <td>${p.berth ? esc(p.berth) : '-'}</td>
    </tr>
  `).join('');
  const wl = t.waitingPosition != null ? ` (WL ${t.waitingPosition})` : '';
  return `
    <div class="ticket-card">
      <div class="ticket-head">
        <div class="pnr">${esc(t.pnr)}</div>
        <span class="status-badge status-${esc(t.status)}">${esc(t.statusDisplay)}${wl}</span>
      </div>
      <div class="ticket-grid">
        <div class="ticket-field"><div class="k">Train</div><div class="v">${esc(t.train.trainNumber)} — ${esc(t.train.trainName)}</div></div>
        <div class="ticket-field"><div class="k">Route</div><div class="v">${esc(t.train.source)} → ${esc(t.train.destination)}</div></div>
        <div class="ticket-field"><div class="k">Journey</div><div class="v">${esc(t.train.departureTime)} → ${esc(t.train.arrivalTime)}</div></div>
        <div class="ticket-field"><div class="k">Booked at</div><div class="v">${esc(t.bookingTime)}</div></div>
        <div class="ticket-field"><div class="k">Total fare</div><div class="v">₹${Number(t.totalFare).toFixed(2)}</div></div>
      </div>
      <table class="passenger-table">
        <thead><tr><th>Name</th><th>Age</th><th>Sex</th><th>Type</th><th>Preference</th><th>Berth</th></tr></thead>
        <tbody>${paxRows}</tbody>
      </table>
      <p style="margin-top:12px;color:var(--muted);font-size:13px">${esc(message || '')}</p>
    </div>
  `;
}

function esc(s) {
  if (s == null) return '';
  return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
}

// ---- init ----
document.addEventListener('DOMContentLoaded', () => {
  initTabs();
  addPassenger();
  $('#bookTrain').addEventListener('change', updateTrainInfo);
  loadAllTrains();
});
