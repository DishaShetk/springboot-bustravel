'use strict';
const API = '/api/v1/bus-bookings';
const $ = id => document.getElementById(id);
const fields = ['passengerName','busNumber','source','destination','travelDate','seatNumber','ticketFare'];
let displayedBookings = [];
let currentUrl = API;
const today = new Date(); today.setMinutes(today.getMinutes() - today.getTimezoneOffset());
const todayText = today.toISOString().slice(0, 10);
$('travelDate').min = todayText;

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
}
function showAlert(message, type = 'success') {
  $('alertArea').innerHTML = `<div class="alert alert-${type} alert-dismissible fade show" role="alert">${escapeHtml(message)}<button type="button" class="btn-close" aria-label="Close"></button></div>`;
  const close = $('alertArea').querySelector('.btn-close');
  if (close) close.addEventListener('click', () => { $('alertArea').innerHTML = ''; });
}
async function request(url, options = {}) {
  let response;
  try { response = await fetch(url, options); }
  catch (error) { throw new Error('Cannot connect to the server. Check that Spring Boot is running on port 8080.'); }
  if (response.status === 204) return null;
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const fieldErrors = data.errors ? Object.values(data.errors).join(' ') : '';
    throw new Error(fieldErrors || data.message || `Request failed (${response.status}).`);
  }
  return data;
}
function readForm() {
  const dto = {};
  fields.forEach(key => { dto[key] = $(key).value.trim(); });
  dto.seatNumber = Number(dto.seatNumber);
  dto.ticketFare = Number(dto.ticketFare);
  return dto;
}
function validateForm() {
  const dto = readForm();
  fields.forEach(key => $(key).classList.toggle('is-invalid', !$(key).checkValidity()));
  if (dto.source && dto.destination && dto.source.toLowerCase() === dto.destination.toLowerCase()) {
    $('destination').classList.add('is-invalid'); showAlert('Source and destination must be different.', 'warning'); return false;
  }
  if (dto.travelDate && dto.travelDate < todayText) { $('travelDate').classList.add('is-invalid'); return false; }
  return $('bookingForm').checkValidity();
}
function resetForm() {
  $('bookingForm').reset(); $('bookingId').value = '';
  $('bookingForm').classList.remove('was-validated');
  $('formTitle').textContent = 'Add a booking'; $('saveBtn').textContent = 'Save booking';
  $('travelDate').min = todayText;
  fields.forEach(key => $(key).classList.remove('is-invalid'));
}
$('bookingForm').addEventListener('submit', async event => {
  event.preventDefault();
  if (!validateForm()) { $('bookingForm').classList.add('was-validated'); return; }
  const id = $('bookingId').value;
  $('saveBtn').disabled = true;
  try {
    await request(id ? `${API}/${id}` : API, { method: id ? 'PUT' : 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(readForm()) });
    showAlert(id ? 'Booking updated successfully.' : 'Ticket booked successfully.');
    resetForm(); await loadBookings();
  } catch (error) { showAlert(error.message, 'danger'); }
  finally { $('saveBtn').disabled = false; }
});
$('resetBtn').addEventListener('click', resetForm);
$('refreshBtn').addEventListener('click', () => loadBookings());
async function loadBookings(url = currentUrl) {
  currentUrl = url;
  $('bookingRows').innerHTML = '<tr><td colspan="7" class="text-center py-5 text-secondary">Loading records…</td></tr>';
  try { displayedBookings = await request(url); setApiStatus(true); renderRows(displayedBookings); updateSummary(displayedBookings); }
  catch (error) { setApiStatus(false); showAlert(error.message, 'danger'); $('recordCount').textContent = 'Unable to load records'; $('bookingRows').innerHTML = '<tr><td colspan="7" class="text-center py-5 text-danger">Could not retrieve bookings.</td></tr>'; }
}
function setApiStatus(ok) {
  const badge = $('apiStatus');
  badge.textContent = ok ? 'REST API connected' : 'REST API unreachable';
  badge.className = `badge rounded-pill px-3 py-2 ${ok ? 'text-bg-success' : 'text-bg-danger'}`;
}
function updateSummary(rows) {
  $('totalBookings').textContent = rows.length;
  $('upcomingBookings').textContent = rows.filter(row => row.travelDate >= todayText).length;
  const total = rows.reduce((sum, row) => sum + Number(row.ticketFare || 0), 0);
  $('totalFare').textContent = `₹${total.toLocaleString('en-IN', {minimumFractionDigits:2, maximumFractionDigits:2})}`;
}
function renderRows(rows) {
  const query = $('quickSearch').value.trim().toLowerCase();
  const filtered = rows.filter(row => [row.bookingId,row.passengerName,row.busNumber,row.source,row.destination,row.travelDate,row.seatNumber].join(' ').toLowerCase().includes(query));
  $('recordCount').textContent = `${filtered.length} of ${rows.length} booking(s)`;
  $('bookingRows').innerHTML = filtered.length ? filtered.map(row => `<tr>
    <td><span class="text-secondary">#</span>${row.bookingId}</td>
    <td class="fw-semibold">${escapeHtml(row.passengerName)}</td>
    <td><div class="fw-semibold">${escapeHtml(row.busNumber)}</div><small class="text-secondary">${escapeHtml(row.source)} → ${escapeHtml(row.destination)}</small></td>
    <td>${escapeHtml(row.travelDate)}</td><td><span class="badge rounded-pill text-bg-light border">${row.seatNumber}</span></td>
    <td>₹${Number(row.ticketFare).toFixed(2)}</td><td class="text-nowrap">
    <button class="btn btn-outline-primary action-btn me-1" type="button" data-edit="${row.bookingId}">Edit</button>
    <button class="btn btn-outline-danger action-btn" type="button" data-delete="${row.bookingId}">Cancel</button></td></tr>`).join('')
    : `<tr><td colspan="7" class="text-center text-secondary py-5">${query ? 'No matching bookings.' : 'No bookings yet. Add your first ticket using the form.'}</td></tr>`;
}
$('quickSearch').addEventListener('input', () => renderRows(displayedBookings));
$('bookingRows').addEventListener('click', async event => {
  const edit = event.target.closest('[data-edit]'); const cancel = event.target.closest('[data-delete]');
  if (edit) {
    try {
      const booking = await request(`${API}/${edit.dataset.edit}`);
      $('bookingId').value = booking.bookingId;
      fields.forEach(key => { $(key).value = booking[key]; });
      $('formTitle').textContent = `Edit booking #${booking.bookingId}`; $('saveBtn').textContent = 'Update booking';
      window.scrollTo({top:0, behavior:'smooth'});
    } catch (error) { showAlert(error.message, 'danger'); }
  }
  if (cancel && window.confirm('Cancel this ticket booking? This action cannot be undone.')) {
    try { await request(`${API}/${cancel.dataset.delete}`, {method:'DELETE'}); showAlert('Booking cancelled successfully.'); await loadBookings(); }
    catch (error) { showAlert(error.message, 'danger'); }
  }
});
function renderReportFields() {
  const type = $('reportType').value;
  if (type === 'route') $('reportFields').innerHTML = '<div class="mb-2"><label class="form-label" for="filterSource">Source</label><input id="filterSource" class="form-control" maxlength="50" placeholder="e.g. Mysuru"></div><label class="form-label" for="filterDest">Destination</label><input id="filterDest" class="form-control" maxlength="50" placeholder="e.g. Bengaluru">';
  else if (type === 'date') $('reportFields').innerHTML = '<label class="form-label" for="filterDate">Travel date</label><input id="filterDate" type="date" class="form-control">';
  else if (type === 'passenger') $('reportFields').innerHTML = '<label class="form-label" for="filterPassenger">Passenger name</label><input id="filterPassenger" class="form-control" maxlength="100" placeholder="Enter passenger name">';
  else $('reportFields').innerHTML = '<small class="text-secondary">Display all saved ticket bookings.</small>';
}
$('reportType').addEventListener('change', renderReportFields);
$('reportBtn').addEventListener('click', async () => {
  const type = $('reportType').value; let url = API;
  if (type === 'route') {
    const source = $('filterSource').value.trim(), destination = $('filterDest').value.trim();
    if (!source || !destination) return showAlert('Enter both source and destination.', 'warning');
    url += `/reports/route?source=${encodeURIComponent(source)}&dest=${encodeURIComponent(destination)}`;
  } else if (type === 'date') {
    const date = $('filterDate').value; if (!date) return showAlert('Choose a travel date.', 'warning');
    url += `/reports/date?travelDate=${encodeURIComponent(date)}`;
  } else if (type === 'passenger') {
    const passenger = $('filterPassenger').value.trim(); if (!passenger) return showAlert('Enter a passenger name.', 'warning');
    url += `/reports/passenger?passengerName=${encodeURIComponent(passenger)}`;
  }
  $('quickSearch').value = ''; await loadBookings(url);
});
$('clearReportBtn').addEventListener('click', () => { $('reportType').value = 'all'; $('quickSearch').value = ''; renderReportFields(); loadBookings(API); });
renderReportFields();
loadBookings();
