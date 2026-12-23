# Backend bundle template

1. Build from a `/Users/tubi/Desktop/CVE REPO/<repo>/` work copy; never modify
   the original `/Users/tubi/Desktop/CVE-*` directories.
2. Put the arm64 ELF at `files/native/libshark_backend_<backend_id>.so` and
   data/profile files under `files/`.
3. Keep `status` as `CANDIDATE` while validating. Only `VERIFIED` bundles are
   accepted by Gradle and `tools/import_backend.py`.
4. Include the upstream `LICENSE`/`NOTICE` and record the source commit.
5. Validate with:
   `python3 tools/import_backend.py --check backends`
6. The Gradle task `prepareSharkBackends` copies only `VERIFIED` bundles into
   `assets/backends/` and `jniLibs/arm64-v8a/`.
