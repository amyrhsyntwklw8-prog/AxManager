<!-- coderabbit-ai-generated:v1 -->

# راه‌اندازی دستیار آنلاین AxManager

این بسته یک نمونهٔ خصوصیِ متنی Qwen3-4B را روی سرور لینوکسی اجرا می‌کند. سرور با رابط فعلی AxManager سازگار است. برای اجرا در اینترنت به یک میزبان لینوکسی، دسترسی نصب با sudo، یک دامنه یا زیردامنهٔ متصل به سرور و گواهی عمومی TLS نیاز است. موقعیت سرور، قیمت و ظرفیت را هنگام انتخاب میزبان بررسی کن. برای شروع وجود یک GPU کافی است تا سرعت و ظرفیت را اندازه بگیری؛ اندازهٔ پایلوت را بر اساس نتیجه انتخاب کن.

## ۱. ساخت موتور و آماده کردن مدل

پیش‌نیازها: Ubuntu با systemd، کامپایلر C/C++، CMake، curl، tar، coreutils، openssl، Python 3 و Nginx. برای CUDA، درایور و ابزار ساخت CUDA سازگار با GPU نیز لازم است. از ریشهٔ مخزن:

```bash
bash deploy/assistant/prepare.sh ./assistant-build cpu
# برای ساخت روی میزبان مجهز به CUDA:
# bash deploy/assistant/prepare.sh ./assistant-build-cuda cuda
```

اسکریپت هش SHA-256 سورس موتور و فایل مدل را بررسی می‌کند. اگر نسخهٔ سالم مدل را از قبل داری، آن را با نام `Qwen3-4B-Q4_K_M.gguf` در پوشهٔ خروجی بگذار تا دوباره دانلود نشود. برای نصب، از مسیر فایل‌های خروجی همان ساخت استفاده کن:

```bash
sudo install -d -m 0755 /opt/axmanager-assistant
sudo install -m 0755 deploy/assistant/serve.sh assistant-build/llama-server /opt/axmanager-assistant/
sudo install -m 0644 assistant-build/Qwen3-4B-Q4_K_M.gguf /opt/axmanager-assistant/
sudo install -d -m 0700 /etc/axmanager-assistant
sudo sh -c 'umask 077; set -C; openssl rand -hex 32 > /etc/axmanager-assistant/api-key'
sudo install -m 0644 deploy/assistant/axmanager-assistant.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now axmanager-assistant
curl --fail http://127.0.0.1:8081/health
```

فرمان ساخت کلید از بازنویسی فایل موجود جلوگیری می‌کند. کلید را از مسیر امن به گوشی منتقل کن. برای اجرای نسخهٔ CUDA به‌جای CPU، در `/etc/axmanager-assistant/inference.env` مقدار `AX_INFERENCE_GPU_LAYERS=all` را بگذار و سرویس را راه‌اندازی مجدد کن. تنظیم `AX_INFERENCE_THREADS` اختیاری است. اگر سرویس به GPU دسترسی ندارد، دسترسی فرایند سرویس را مطابق میزبان تنظیم کن.

## ۲. HTTPS و اتصال گوشی

پس از ساخت DNS و دریافت گواهی عمومی، در یک کپی از `nginx.conf` دامنهٔ نمونه و مسیر گواهی را جایگزین کن. آن را در `/etc/nginx/conf.d/axmanager-assistant.conf` نصب کن، سپس با `sudo nginx -t` بررسی و با `sudo systemctl reload nginx` بارگذاری کن. برای سرویس HTTPS فقط پورت ۴۴۳ را عمومی کن. موتور روی `127.0.0.1:8081` می‌ماند. پس از تمدید گواهی، Nginx را دوباره بارگذاری کن.

در AxManager، **VSCode ← دستیار هوش مصنوعی ← سرویس آنلاین** را باز کن. نشانی را به صورت `https://نام-دامنه/v1/chat/completions`، نام مدل را `qwen3-4b` و کلید API را در برنامه وارد کن. گزینهٔ **دریافت فهرست مدل‌ها** باید مدل را نشان بدهد. نوشته یا پیوست انتخاب‌شده فقط هنگام ارسال به سرویس می‌رود. این پایلوت برای گفت‌وگوی متنی است. اگر خطای طول ورودی گرفتی، پرسش را کوتاه‌تر کن یا تاریخچهٔ همین اتصال را پاک کن.

## ۳. آزمون تحویل

از یک دستگاه خارج از میزبان، پس از دریافت امن کلید و ذخیرهٔ محلی آن با دسترسی محدود:

```bash
python3 deploy/assistant/smoke.py https://assistant.example.com /path/to/private-key-file
```

آزمون، رد درخواست بدون کلید، پنهان بودن مسیر سلامت داخلی، کشف مدل و یک پاسخ فارسی را می‌سنجد. سپس از گوشی هم یک پرسش واقعی بفرست. این آزمون یک درخواست را می‌سنجد؛ برای سرویس چندکاربره، زمان پاسخ، نرخ خطا و هزینه را زیر بار اندازه بگیر. فایل استقرار سقف اولیهٔ اتصال، نرخ و حجم درخواست دارد. از کلید مشترک پایلوت برای کاربران عمومی استفاده نکن. برای توقف، ابتدا مسیر Nginx را غیرفعال و بعد سرویس را با `sudo systemctl disable --now axmanager-assistant` متوقف کن.
