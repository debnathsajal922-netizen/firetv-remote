# FireTV Bluetooth Remote (Redmi Smart Fire TV `TTE_L32MA-FVIN`)

এই প্রজেক্টটি **কোনো ইন্টারনেট ছাড়াই** ব্লুটুথ (`BluetoothHidDevice`) দিয়ে আপনার Redmi Smart Fire TV কন্ট্রোল করার জন্য তৈরি। টিভিতে কোনো অ্যাপ ইনস্টল করতে হবে না।

## মোবাইল দিয়েই ফ্রি-তে APK বানানোর ধাপ (পিসি ছাড়াই)

1. আপনার ফোনে `FireTVBluetoothRemote.zip` ফাইলটি **Extract (Unzip)** করুন।
2. মোবাইলের Chrome ব্রাউজারে [github.com](https://github.com) খুলে একটি ফ্রি অ্যাকাউন্ট লগইন করুন।
3. **New Repository** তৈরি করুন (যেমন নাম দিন: `firetv-bt-remote`)।
4. Repository-তে গিয়ে **uploading an existing file** অপশনে ক্লিক করে Extract করা ফোল্ডারের সব ফাইল (`.github` ফোল্ডারসহ) আপলোড করে **Commit changes** দিন।
5. এবার উপরের **Actions** ট্যাবে যান — দেখবেন **Build FireTV Remote APK** অটোমেটিক রান হচ্ছে (২–৩ মিনিট লাগবে)।
6. বিল্ড সবুজ (✓) হয়ে গেলে সেটিতে ক্লিক করে নিচে **Artifacts** সেকশন থেকে `FireTV-Bluetooth-Remote-APK` ডাউনলোড করুন। এর ভেতরেই আপনার `app-debug.apk` থাকবে — সেটি ফোনে ইনস্টল করুন।

## প্রথমবার Redmi Fire TV (`L32MA-FVIN`) পেয়ার করার নিয়ম

1. ফোনে অ্যাপটি ওপেন করে Bluetooth পারমিশন **Allow** করুন।
2. Redmi Fire TV-তে যান: **Settings → Controllers & Bluetooth Devices → Other Bluetooth Devices → Add Bluetooth Devices**।
3. ফোনের Bluetooth Settings খুলে টিভির সাথে একবার **Pair** করুন।
4. এবার এই অ্যাপে ফিরে এসে **Select TV** বাটনে চাপুন এবং আপনার Redmi Fire TV সিলেক্ট করুন।

## অটো-কানেক্ট ঠিকমতো চালু রাখার সেটিংস

* **Oppo Reno 7 5G (ColorOS):** App Info → Battery Usage → **Allow background activity** ও **Allow auto launch** অন করে দিন।
* **Vivo 1904 / Y12 (Funtouch OS):** Settings → Battery → High Background Power Consumption → এই অ্যাপটি অন করে দিন।
