/* =============================================================
   Smart Apply & Gap Analyzer — Frontend logic
   -------------------------------------------------------------
   Plain vanilla JS (no framework, no build step). Just open
   index.html in a browser (or serve it with any static server)
   and it talks to the Spring Boot backend over fetch().

   State that carries between steps:
     - resumeId   : returned after uploading a resume
     - analysisId : returned after running a match
   Both are kept in memory only (simple variables below).
   ============================================================= */

// ---------------------------------------------------------------
// 0. Small state + helpers
// ---------------------------------------------------------------
let resumeId = null;
let analysisId = null;

// Backend URL is editable via the settings drawer (gear icon) and
// persisted in localStorage so you don't have to re-type it every time.
function getBackendUrl() {
  return localStorage.getItem('smartapply_backend_url') || 'http://localhost:8080';
}

const toastEl = document.getElementById('toast');
let toastTimer = null;

/** Shows a small floating message at the bottom of the screen. */
function showToast(message, type = 'info') {
  toastEl.textContent = message;
  toastEl.className = 'toast ' + type;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.add('hidden'), 4000);
}

/** Wraps fetch() with basic error handling so every API call behaves consistently. */
async function apiCall(path, options = {}) {
  const url = getBackendUrl() + path;
  try {
    const response = await fetch(url, options);
    if (!response.ok) {
      const errorBody = await response.json().catch(() => ({}));
      throw new Error(errorBody.message || `Request failed (${response.status})`);
    }
    return response;
  } catch (err) {
    // A network-level failure (backend not running, wrong URL, CORS, etc.)
    if (err.message === 'Failed to fetch') {
      throw new Error('Could not reach the backend. Is it running at ' + getBackendUrl() + '?');
    }
    throw err;
  }
}

// ---------------------------------------------------------------
// 1. NAVBAR — switching between the 4 steps
// ---------------------------------------------------------------
const tabs = document.querySelectorAll('.tab');
const panels = document.querySelectorAll('.panel');

function goToStep(step) {
  tabs.forEach(t => t.classList.toggle('active', t.dataset.step === step));
  panels.forEach(p => p.classList.toggle('active', p.id === 'panel-' + step));
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

tabs.forEach(tab => {
  tab.addEventListener('click', () => goToStep(tab.dataset.step));
});

// "Continue to ..." buttons at the bottom of each result card
document.getElementById('goToMatchBtn').addEventListener('click', () => goToStep('match'));
document.getElementById('goToLetterBtn').addEventListener('click', () => goToStep('letter'));
document.getElementById('goToExportBtn').addEventListener('click', () => goToStep('export'));

// ---------------------------------------------------------------
// 2. SETTINGS DRAWER — backend URL
// ---------------------------------------------------------------
const settingsBtn = document.getElementById('settingsBtn');
const settingsDrawer = document.getElementById('settingsDrawer');
const backendUrlInput = document.getElementById('backendUrl');

backendUrlInput.value = getBackendUrl();

settingsBtn.addEventListener('click', () => settingsDrawer.classList.toggle('open'));

document.getElementById('saveSettings').addEventListener('click', () => {
  localStorage.setItem('smartapply_backend_url', backendUrlInput.value.trim());
  showToast('Backend URL saved', 'success');
  settingsDrawer.classList.remove('open');
});

// ---------------------------------------------------------------
// 3. STEP 01 — UPLOAD RESUME
//    Calls: POST /api/resume/upload  (multipart/form-data)
// ---------------------------------------------------------------
const dropzone = document.getElementById('dropzone');
const resumeFileInput = document.getElementById('resumeFile');
const dzText = document.getElementById('dzText');

// Update the dropzone label once a file is chosen
resumeFileInput.addEventListener('change', () => {
  if (resumeFileInput.files.length > 0) {
    dzText.textContent = resumeFileInput.files[0].name;
  }
});

// Basic drag-and-drop support on the dropzone
['dragover', 'dragleave', 'drop'].forEach(eventName => {
  dropzone.addEventListener(eventName, (e) => e.preventDefault());
});
dropzone.addEventListener('dragover', () => dropzone.classList.add('drag-over'));
dropzone.addEventListener('dragleave', () => dropzone.classList.remove('drag-over'));
dropzone.addEventListener('drop', (e) => {
  dropzone.classList.remove('drag-over');
  if (e.dataTransfer.files.length > 0) {
    resumeFileInput.files = e.dataTransfer.files;
    dzText.textContent = e.dataTransfer.files[0].name;
  }
});

document.getElementById('uploadForm').addEventListener('submit', async (e) => {
  e.preventDefault();

  const file = resumeFileInput.files[0];
  if (!file) {
    showToast('Please choose a resume file first.', 'error');
    return;
  }

  const uploadBtn = document.getElementById('uploadBtn');
  uploadBtn.disabled = true;
  uploadBtn.textContent = 'Parsing...';

  try {
    const formData = new FormData();
    formData.append('file', file);

    const response = await apiCall('/api/resume/upload', {
      method: 'POST',
      body: formData
      // NOTE: don't set a Content-Type header manually for FormData —
      // the browser sets the correct multipart boundary automatically.
    });

    const data = await response.json();
    resumeId = data.resumeId;

    // Render extracted info
    document.getElementById('resEducation').textContent = data.education || 'Not found';
    document.getElementById('resExperience').textContent = data.experience || 'Not found';

    const skillsContainer = document.getElementById('resSkills');
    skillsContainer.innerHTML = '';
    (data.skills || []).forEach(skill => {
      const chip = document.createElement('span');
      chip.className = 'chip';
      chip.textContent = skill;
      skillsContainer.appendChild(chip);
    });

    document.getElementById('uploadResult').classList.remove('hidden');
    showToast('Resume parsed successfully!', 'success');

  } catch (err) {
    showToast(err.message, 'error');
  } finally {
    uploadBtn.disabled = false;
    uploadBtn.textContent = 'Parse resume';
  }
});

// ---------------------------------------------------------------
// 4. STEP 02 — MATCH AGAINST JOB DESCRIPTION
//    Calls: POST /api/match
// ---------------------------------------------------------------
document.getElementById('matchForm').addEventListener('submit', async (e) => {
  e.preventDefault();

  if (!resumeId) {
    showToast('Please upload a resume first (Step 01).', 'error');
    goToStep('upload');
    return;
  }

  const jobDescription = document.getElementById('jobDescription').value.trim();
  if (!jobDescription) {
    showToast('Please paste a job description.', 'error');
    return;
  }

  const matchBtn = document.getElementById('matchBtn');
  matchBtn.disabled = true;
  matchBtn.textContent = 'Analyzing...';

  try {
    const response = await apiCall('/api/match', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ resumeId, jobDescription })
    });

    const data = await response.json();
    analysisId = data.analysisId;

    renderGauge(data.matchPercentage);
    document.getElementById('verdictText').textContent = data.verdict;

    const matchedContainer = document.getElementById('matchedSkills');
    matchedContainer.innerHTML = '';
    (data.matchedSkills || []).forEach(skill => {
      const chip = document.createElement('span');
      chip.className = 'chip';
      chip.textContent = skill;
      matchedContainer.appendChild(chip);
    });

    const missingContainer = document.getElementById('missingSkills');
    missingContainer.innerHTML = '';
    (data.missingSkills || []).forEach(gap => {
      const row = document.createElement('div');
      row.className = 'gap-item';
      row.innerHTML = `
        <span class="gap-skill">${gap.skill}</span>
        <a href="${gap.learnResourceUrl}" target="_blank" rel="noopener">Learn this &rarr;</a>
      `;
      missingContainer.appendChild(row);
    });

    document.getElementById('matchResult').classList.remove('hidden');
    showToast('Match analysis complete!', 'success');

  } catch (err) {
    showToast(err.message, 'error');
  } finally {
    matchBtn.disabled = false;
    matchBtn.textContent = 'Analyze match';
  }
});

/** Draws the circular gauge and colors it green / amber / red depending on the score. */
function renderGauge(percentage) {
  const circumference = 440; // matches stroke-dasharray in style.css
  const offset = circumference - (percentage / 100) * circumference;

  const gaugeFill = document.getElementById('gaugeFill');
  gaugeFill.style.strokeDashoffset = offset;

  let color = '#1E7F5C'; // match green
  if (percentage < 45) {
    color = '#B33F3F'; // danger red
  } else if (percentage < 75) {
    color = '#C9762C'; // gap amber
  }
  gaugeFill.style.stroke = color;

  document.getElementById('gaugeNumber').textContent = Math.round(percentage);
}

// ---------------------------------------------------------------
// 5. STEP 03 — AI COVER LETTER
//    Calls: POST /api/cover-letter/generate
// ---------------------------------------------------------------
document.getElementById('letterForm').addEventListener('submit', async (e) => {
  e.preventDefault();

  if (!analysisId) {
    showToast('Please run a match first (Step 02).', 'error');
    goToStep('match');
    return;
  }

  const letterBtn = document.getElementById('letterBtn');
  letterBtn.disabled = true;
  letterBtn.textContent = 'Writing...';

  try {
    const response = await apiCall('/api/cover-letter/generate', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        analysisId,
        applicantName: document.getElementById('applicantName').value.trim(),
        companyName: document.getElementById('companyName').value.trim(),
        roleTitle: document.getElementById('roleTitle').value.trim()
      })
    });

    const data = await response.json();
    document.getElementById('letterText').textContent = data.coverLetterText;
    document.getElementById('letterResult').classList.remove('hidden');
    showToast('Cover letter generated!', 'success');

  } catch (err) {
    showToast(err.message, 'error');
  } finally {
    letterBtn.disabled = false;
    letterBtn.textContent = 'Write cover letter';
  }
});

// ---------------------------------------------------------------
// 6. STEP 04 — EXPORT (PDF / DOCX)
//    Calls: GET /api/export/pdf/{id}  and  GET /api/export/docx/{id}
// ---------------------------------------------------------------
async function downloadFile(path, fallbackName) {
  if (!analysisId) {
    showToast('Please generate a cover letter first (Step 03).', 'error');
    goToStep('letter');
    return;
  }

  try {
    const response = await apiCall(path + analysisId, { method: 'GET' });
    const blob = await response.blob();

    // Trigger a browser download using a temporary <a> link
    const downloadUrl = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = downloadUrl;
    link.download = fallbackName;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(downloadUrl);

    showToast('Download started!', 'success');
  } catch (err) {
    showToast(err.message, 'error');
  }
}

document.getElementById('downloadPdfBtn').addEventListener('click', () => {
  downloadFile('/api/export/pdf/', 'cover-letter.pdf');
});

document.getElementById('downloadDocxBtn').addEventListener('click', () => {
  downloadFile('/api/export/docx/', 'cover-letter.docx');
});
