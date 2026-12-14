# -*- coding: utf-8 -*-
import os, sys, zipfile, time
base = r"D:\Code\vite\期末项目考核\_deliver"
root = os.path.join(base, "课程大作业上交（傅展鹏 3242508217）")
out = r"D:\Code\vite\期末项目考核\期末项目提交_傅展鹏_3242508217.zip"
t0 = time.time()
count = 0
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as z:
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames.sort()
        for name in sorted(filenames):
            full = os.path.join(dirpath, name)
            arc = os.path.join("课程大作业上交（傅展鹏 3242508217）", os.path.relpath(full, root))
            z.write(full, arc)
            count += 1
print("files:", count, "size MB:", round(os.path.getsize(out)/1024/1024, 1), "seconds:", round(time.time()-t0,1))
