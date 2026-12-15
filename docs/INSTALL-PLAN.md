# Install plan: Samsung One UI → clean Android (original parts)

Phone: SM-A505F, firmware `A505FDDS9CWA2` (bootloader rev 9), Treble supported.
Rule: every file comes from its original public source, with a link and a SHA-256 hash recorded here.

## Parts
| Part | Source | Status |
|------|--------|--------|
| Stock firmware `A505FDDS9CWA2` (INS) | Samsung servers via [Bifrost](https://github.com/zacharee/Bifrost) 2.1.4 (user ran it with their own IMEI) | ✅ all 5 parts pass Samsung's MD5 trailers (**undo button**) |
| Flash tool | **Odin3** (Windows standard). [Thor](https://github.com/Samsung-Loki/Thor) was archived in 2025, so we don't use it | to get |
| Recovery | Official TWRP 3.7.0 `twrp-3.7.0_11-0-a505f.img.tar`, [twrp.me](https://twrp.me/samsung/samsunggalaxya505f.html) | ✅ sha256 `9034d7bfb18284e9b8f062672f111facf356ad4a717c0b224cc320c177b2e0bc` **matches official** |
| vbmeta with verification disabled | ✅ built (user-approved) → `files/vbmeta/vbmeta_disabled.tar`. Built with AOSP [avbtool](https://android.googlesource.com/platform/external/avb/): `avbtool make_vbmeta_image --flags 3 --padding_size 4096 --output vbmeta.img`, then tar it for Odin | waiting for user approval |
| Encryption/protection disabler | [ianmacd/multidisabler-samsung](https://github.com/ianmacd/multidisabler-samsung) v3.1, commit `df9e06e` (2020; handles the A50 / exynos9610). Zipped from the repo's `update-binary` | ✅ sha256 `aac2672142fe719589be7c5f98562d948ae29070dbfe79ba0303badb1b80b0f7` |
| Kernel + root | [FreshROMs Mint 1413](https://github.com/FreshROMs/android_kernel_samsung_exynos9610_mint/releases/tag/xbeta-1413_a50dx) `A11.AOSP-Enforcing-KSU` (matches the stock Android 11 vendor) | ✅ sha256 `ed93b5d4646f6d1304ef33f975593ec61e90cdf9e0e9b877fb8572de41c72939` |
| OS (system image) | [MisterZtr LineageOS 23.2 GSI](https://github.com/MisterZtr/LineageOS_gsi/releases/tag/v2026.05.24-lineage23.2) `LineageOS-23.2-20260524-VANILLA-EXT4-GSI.7z` (SourceForge) | ✅ md5 `341fd678e507d8bfe790c4910d443bea` **matches official**; .img 2.6 GB (system partition 5.0 GB) |

## Steps
| # | Step | Wipes? | Reversible? |
|---|------|--------|-------------|
| 0 | Back up the phone, download stock firmware + tools | no | yes |
| 1 | Unlock the bootloader (download mode → long-press Vol Up) | **yes** | relock possible, but **Knox trips forever** |
| 2 | Flash TWRP + disabled vbmeta with Odin | no | yes (stock firmware) |
| 3 | In TWRP: format data, flash multidisabler | yes | yes |
| 4 | Flash the GSI system image + Mint kernel | — | yes |
| 5 | Boot, then test: calls, data, Wi-Fi, BT, GPS, camera, **vibration**, speaker | — | — |

## Vibration (must-have)
- The hardware is a simple kernel interface: `/sys/class/timed_output/vibrator/enable` (write milliseconds).
- The stock vendor includes the standard `android.hardware.vibrator@1.3` HAL as well as Samsung's own `ISehVibrator@2.2`.
- The repack ROMs break vibration, probably because they swap in a different vendor.
- On a GSI with the stock vendor, the standard HAL may just work. If not, fixes:
  1. a KernelSU module with a vibrator HAL that writes to `timed_output`
  2. at minimum, our dock app vibrates through root directly
