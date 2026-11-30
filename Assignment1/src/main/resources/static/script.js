const fileInput = document.getElementById('file');
const btn  = document.getElementById('btn');
const msg  = document.getElementById('msg');
const bar  = document.getElementById('bar');
const fill = document.getElementById('fill');

let selected = null;  
function formatSize(bytes) {
   if (bytes < 1024) return bytes + ' B';
   if (bytes < 1048576) return (bytes / 1024).toFixed(1) + ' KB';
   if (bytes < 1073741824) return (bytes / 1048576).toFixed(2) + ' MB';
   return (bytes / 1073741824).toFixed(2) + ' GB';
    }
   function show(text, cls) {
       msg.textContent = text;
       msg.className = 'msg ' + cls;
       msg.style.display = 'block';
     }
	 
	 fileInput.addEventListener('change', () => {
		msg.style.display = 'none';
		bar.style.display = 'none';
		fill.style.width = '0';
		
		const file = fileInput.files[0];
		if (!file) return;
		if (!file.type.startsWith('video/')){
			selected = null;
			btn.disabled = true;
			document.getElementById('info').style.display = 'none';
			document.getElementById('preview').style.display = none;
			show('That is not a video. Choose an mp4, mov, OR webm file', 'err');
			return;
		}
		
		selected = file;
		
		document.getElementById('name').textContent = file.name;
		document.getElementById('size').textContent = formateSize(file.name);
		document.getElementById('type').textContent = file.type;
		docment.getElementById('info').style.display = 'block';
		
		const preview = document.getElementById('preview');
		preview.src = URL.createObjectURL(file);
		preview.style.display = 'block';
		btn.disabled = false;
		show('Video selected from your device: ' + file.name, 'ok');
	 });
	 // --- SIMULATED upload (fills the bar in 2 seconds) ---
	 btn.addEventListener('click', () => {
		if (!selected) return;
		btn.disabled = true;
		msg.style.display = 'none';
		bar.style.display = 'block';
		
		let percent = 0;
		const timer = setInterval(() => {
			percent += 10;
			fill.style.width = percent + '%';
			if (percent >= 100) {
				clearInterval(timer);
				done();
			}
		}, 200);
		/* --- REAL upload: replace the simulation above with this ---
		const formData = new FormData();
		formData.append('video', selected);

		const xhr = new XMLHttpRequest();
		xhr.open('POST', '/upload');                 // your server URL
		xhr.upload.onprogress = (e) => {
		  fill.style.width = (e.loaded / e.total * 100) + '%';
		};
		xhr.onload  = () => xhr.status < 300 ? done() : fail();
		xhr.onerror = fail;
		xhr.send(formData);
		*/
	 });
	 
	 function done(){
	show('Successfully selected the video from local and uploaded: ' +
	         selected.name + ' (' + formatSize(selected.size) + ')', 'ok');
			 
	btn.textContent = 'Upload another video';
	btn.disabled = false;
	btn.onclick = () => { fileInput.value = ''; fileInput.click(); };
	}
	function fail() {
	   show('Upload failed. Check your connection and try again.', 'err');
	   btn.disabled = false;
	 }
