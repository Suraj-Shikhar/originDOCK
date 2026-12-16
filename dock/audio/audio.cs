// PC audio for the dock: list devices, volume, mute, switch default output/input.
// Build (no install needed): C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe /nologo /out:audio.exe audio.cs
// Usage: audio list | audio vol <0-100> | audio mute | audio micmute | audio default <deviceId>
//        audio apps | audio appvol <processName> <0-100>   -> per-app volume (the Windows volume mixer)
//        audio loopback   -> streams what the PC is playing: header line "PCM <rate> <channels>" + newline, then 16-bit PCM
using System;
using System.Runtime.InteropServices;
using System.Text;

[ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class MMDeviceEnumerator { }
[ComImport, Guid("870AF99C-171D-4F9E-AF0D-E63DF40C2BC9")] class PolicyConfigClient { }

[Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDeviceEnumerator {
    int EnumAudioEndpoints(int flow, int stateMask, out IMMDeviceCollection devices);
    int GetDefaultAudioEndpoint(int flow, int role, out IMMDevice device);
}
[Guid("0BD7A1BE-7A1A-44DB-8397-CC5392387B5E"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDeviceCollection {
    int GetCount(out uint count);
    int Item(uint index, out IMMDevice device);
}
[Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDevice {
    int Activate(ref Guid iid, int clsCtx, IntPtr p, [MarshalAs(UnmanagedType.IUnknown)] out object iface);
    int OpenPropertyStore(int access, out IPropertyStore store);
    int GetId([MarshalAs(UnmanagedType.LPWStr)] out string id);
}
[Guid("886D8EEB-8CF2-4446-8D02-CDBA1DBDCF99"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IPropertyStore {
    int GetCount(out int count);
    int GetAt(int i, out PropertyKey key);
    int GetValue(ref PropertyKey key, out PropVariant value);
}
[StructLayout(LayoutKind.Sequential)] struct PropertyKey { public Guid fmtid; public int pid; }
[StructLayout(LayoutKind.Sequential)] struct PropVariant { public ushort vt, r1, r2, r3; public IntPtr p, p2; }

[Guid("5CDF2C82-841E-4546-9722-0CF74078229A"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioEndpointVolume { // vtable order matters; unused slots are placeholders
    int RegisterControlChangeNotify(IntPtr n); int UnregisterControlChangeNotify(IntPtr n); int GetChannelCount(out int c);
    int SetMasterVolumeLevel(float db, ref Guid ctx);
    int SetMasterVolumeLevelScalar(float level, ref Guid ctx);
    int GetMasterVolumeLevel(out float db);
    int GetMasterVolumeLevelScalar(out float level);
    int SetChannelVolumeLevel(int ch, float db, ref Guid ctx); int SetChannelVolumeLevelScalar(int ch, float l, ref Guid ctx);
    int GetChannelVolumeLevel(int ch, out float db); int GetChannelVolumeLevelScalar(int ch, out float l);
    int SetMute([MarshalAs(UnmanagedType.Bool)] bool mute, ref Guid ctx);
    int GetMute([MarshalAs(UnmanagedType.Bool)] out bool mute);
}
[Guid("F8679F50-850A-41CF-9C72-430F290290C8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IPolicyConfig { // undocumented but stable since Windows 7; what the Windows sound flyout uses
    int GetMixFormat(); int GetDeviceFormat(); int ResetDeviceFormat(); int SetDeviceFormat(); int GetProcessingPeriod();
    int SetProcessingPeriod(); int GetShareMode(); int SetShareMode(); int GetPropertyValue(); int SetPropertyValue();
    int SetDefaultEndpoint([MarshalAs(UnmanagedType.LPWStr)] string id, int role);
}

[Guid("1CB9AD4C-DBFA-4c32-B178-C2F568A703B2"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioClient {
    int Initialize(int shareMode, int streamFlags, long bufferDuration, long periodicity, IntPtr format, IntPtr session);
    int GetBufferSize(out uint frames); int GetStreamLatency(out long latency); int GetCurrentPadding(out uint frames);
    int IsFormatSupported(int shareMode, IntPtr format, out IntPtr closest);
    int GetMixFormat(out IntPtr format);
    int GetDevicePeriod(out long def, out long min);
    int Start(); int Stop(); int Reset(); int SetEventHandle(IntPtr h);
    int GetService(ref Guid iid, [MarshalAs(UnmanagedType.IUnknown)] out object service);
}
[Guid("C8ADBD64-E71E-48a0-A4DE-185C395CD317"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioCaptureClient {
    int GetBuffer(out IntPtr data, out uint frames, out uint flags, out ulong devicePos, out ulong qpcPos);
    int ReleaseBuffer(uint frames);
    int GetNextPacketSize(out uint frames);
}

[Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioSessionManager2 { // IAudioSessionManager's 2 methods first, then ours
    int GetAudioSessionControl(IntPtr a, int b, out IntPtr c); int GetSimpleAudioVolume(IntPtr a, int b, out IntPtr c);
    int GetSessionEnumerator(out IAudioSessionEnumerator e);
}
[Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioSessionEnumerator {
    int GetCount(out int n);
    int GetSession(int i, [MarshalAs(UnmanagedType.IUnknown)] out object session);
}
[Guid("bfb7ff88-7239-4fc9-8fa2-07c950be9c6d"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioSessionControl2 { // IAudioSessionControl's 9 methods first
    int GetState(out int state); int GetDisplayName(out IntPtr n); int SetDisplayName(); int GetIconPath(out IntPtr p); int SetIconPath();
    int GetGroupingParam(out Guid g); int SetGroupingParam(); int RegisterAudioSessionNotification(IntPtr n); int UnregisterAudioSessionNotification(IntPtr n);
    int GetSessionIdentifier(out IntPtr id); int GetSessionInstanceIdentifier(out IntPtr id);
    int GetProcessId(out uint pid);
    [PreserveSig] int IsSystemSoundsSession();
}
[Guid("87CE5498-68D6-44E5-9215-6DA47EF883D8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISimpleAudioVolume {
    int SetMasterVolume(float level, ref Guid ctx); int GetMasterVolume(out float level);
    int SetMute([MarshalAs(UnmanagedType.Bool)] bool mute, ref Guid ctx); int GetMute([MarshalAs(UnmanagedType.Bool)] out bool mute);
}

static class Program {
    const int Render = 0, Capture = 1, Active = 1;
    static readonly IMMDeviceEnumerator En = (IMMDeviceEnumerator)new MMDeviceEnumerator();
    static PropertyKey FriendlyName = new PropertyKey { fmtid = new Guid("a45c254e-df1c-4efd-8020-67d146a850e0"), pid = 14 };

    static string Id(IMMDevice d) { string id; d.GetId(out id); return id; }
    static string Name(IMMDevice d) {
        IPropertyStore s; d.OpenPropertyStore(0, out s);
        PropVariant v; s.GetValue(ref FriendlyName, out v);
        return v.vt == 31 ? Marshal.PtrToStringUni(v.p) : "?";
    }
    static string Json(string s) {
        var b = new StringBuilder("\"");
        foreach (char c in s) b.Append(c == '"' || c == '\\' ? "\\" + c : c < ' ' ? " " : c.ToString());
        return b.Append('"').ToString();
    }
    static string Devices(int flow) {
        IMMDeviceCollection all; En.EnumAudioEndpoints(flow, Active, out all);
        IMMDevice def; string defId = En.GetDefaultAudioEndpoint(flow, 0, out def) == 0 ? Id(def) : "";
        uint n; all.GetCount(out n);
        var b = new StringBuilder("[");
        for (uint i = 0; i < n; i++) {
            IMMDevice d; all.Item(i, out d);
            string id = Id(d);
            b.Append(i > 0 ? "," : "").Append("{\"id\":" + Json(id) + ",\"name\":" + Json(Name(d)) + ",\"default\":" + (id == defId ? "true" : "false") + "}");
        }
        return b.Append(']').ToString();
    }
    static IAudioEndpointVolume Volume(int flow = Render) {
        IMMDevice d; En.GetDefaultAudioEndpoint(flow, 0, out d);
        Guid iid = typeof(IAudioEndpointVolume).GUID; object o;
        d.Activate(ref iid, 23 /* CLSCTX_ALL */, IntPtr.Zero, out o);
        return (IAudioEndpointVolume)o;
    }

    // Every app currently able to make sound on the default output, merged by process name (a browser has many).
    static int Apps(string only, int level) {
        IMMDevice d; En.GetDefaultAudioEndpoint(Render, 0, out d);
        Guid iid = typeof(IAudioSessionManager2).GUID; object o;
        d.Activate(ref iid, 23, IntPtr.Zero, out o);
        IAudioSessionEnumerator e; ((IAudioSessionManager2)o).GetSessionEnumerator(out e);
        int n; e.GetCount(out n);
        var seen = new System.Collections.Generic.Dictionary<string, string>();
        Guid ctx = Guid.Empty;
        for (int i = 0; i < n; i++) {
            object so; e.GetSession(i, out so);
            var c = (IAudioSessionControl2)so;
            int state; c.GetState(out state);
            if (state == 2) continue; // expired
            uint pid; c.GetProcessId(out pid);
            string key, label;
            if (c.IsSystemSoundsSession() == 0) { key = "system"; label = "System sounds"; }
            else {
                try {
                    var p = System.Diagnostics.Process.GetProcessById((int)pid);
                    key = p.ProcessName; label = key;
                    try { var desc = p.MainModule.FileVersionInfo.FileDescription; if (!string.IsNullOrEmpty(desc)) label = desc; } catch (Exception) { }
                } catch (ArgumentException) { continue; } // process already gone
            }
            var v = (ISimpleAudioVolume)so;
            if (only != null) { if (key == only) v.SetMasterVolume(level / 100f, ref ctx); continue; }
            if (seen.ContainsKey(key)) continue;
            float lv; v.GetMasterVolume(out lv);
            seen[key] = "{\"id\":" + Json(key) + ",\"name\":" + Json(label) + ",\"vol\":" + (int)Math.Round(lv * 100) + "}";
        }
        if (only != null) return Apps(null, 0);
        Console.WriteLine("[" + string.Join(",", seen.Values) + "]");
        return 0;
    }

    // Copies what the default output device is playing (WASAPI loopback) to stdout as 16-bit PCM.
    static int Loopback() {
        IMMDevice d; En.GetDefaultAudioEndpoint(Render, 0, out d);
        Guid iid = typeof(IAudioClient).GUID; object o;
        d.Activate(ref iid, 23, IntPtr.Zero, out o);
        var client = (IAudioClient)o;
        IntPtr fmt; client.GetMixFormat(out fmt);
        int tag = Marshal.ReadInt16(fmt), ch = Marshal.ReadInt16(fmt, 2), rate = Marshal.ReadInt32(fmt, 4), bits = Marshal.ReadInt16(fmt, 14);
        bool isFloat = tag == 3 || (tag == unchecked((short)0xFFFE) && Marshal.ReadInt32(fmt, 24) == 3); // IEEE float subformat
        Marshal.ThrowExceptionForHR(client.Initialize(0, 0x00020000 /* LOOPBACK */, 2000000 /* 200 ms */, 0, fmt, IntPtr.Zero));
        Guid capIid = typeof(IAudioCaptureClient).GUID; object c; client.GetService(ref capIid, out c);
        var cap = (IAudioCaptureClient)c;
        var stdout = Console.OpenStandardOutput();
        byte[] head = Encoding.ASCII.GetBytes("PCM " + rate + " 2" + (char)10);
        stdout.Write(head, 0, head.Length); stdout.Flush();
        client.Start();
        int frameBytes = ch * bits / 8;
        byte[] raw = new byte[0], outBuf = new byte[0];
        while (true) {
            System.Threading.Thread.Sleep(5);
            uint next; cap.GetNextPacketSize(out next);
            while (next > 0) {
                IntPtr data; uint frames, flags; ulong p1, p2;
                cap.GetBuffer(out data, out frames, out flags, out p1, out p2);
                int n = (int)frames;
                if (outBuf.Length < n * 4) outBuf = new byte[n * 4];
                if ((flags & 2) != 0) Array.Clear(outBuf, 0, n * 4); // AUDCLNT_BUFFERFLAGS_SILENT
                else {
                    if (raw.Length < n * frameBytes) raw = new byte[n * frameBytes];
                    Marshal.Copy(data, raw, 0, n * frameBytes);
                    for (int i = 0; i < n; i++) for (int k = 0; k < 2; k++) {  // keep the first 2 channels
                        int src = i * frameBytes + Math.Min(k, ch - 1) * bits / 8;
                        float v = isFloat ? BitConverter.ToSingle(raw, src) : bits == 16 ? BitConverter.ToInt16(raw, src) / 32768f : BitConverter.ToInt32(raw, src) / 2147483648f;
                        short sv = (short)Math.Max(-32768, Math.Min(32767, v * 32767));
                        outBuf[(i * 2 + k) * 2] = (byte)sv; outBuf[(i * 2 + k) * 2 + 1] = (byte)(sv >> 8);
                    }
                }
                cap.ReleaseBuffer(frames);
                try { stdout.Write(outBuf, 0, n * 4); stdout.Flush(); } catch (System.IO.IOException) { return 0; } // listener gone
                cap.GetNextPacketSize(out next);
            }
        }
    }

    static int Main(string[] a) {
        Console.OutputEncoding = Encoding.UTF8;
        string cmd = a.Length > 0 ? a[0] : "list";
        if (cmd == "loopback") return Loopback();
        if (cmd == "apps") return Apps(null, 0);
        if (cmd == "appvol" && a.Length > 2) return Apps(a[1], Math.Max(0, Math.Min(100, int.Parse(a[2]))));
        Guid ctx = Guid.Empty;
        if (cmd == "vol" && a.Length > 1) Volume().SetMasterVolumeLevelScalar(Math.Max(0, Math.Min(100, int.Parse(a[1]))) / 100f, ref ctx);
        else if (cmd == "mute" || cmd == "micmute") { bool m; var v = Volume(cmd == "mute" ? Render : Capture); v.GetMute(out m); v.SetMute(!m, ref ctx); }
        else if (cmd == "default" && a.Length > 1) {
            var p = (IPolicyConfig)new PolicyConfigClient();
            for (int role = 0; role < 3; role++) p.SetDefaultEndpoint(a[1], role); // console, multimedia, communications
        }
        else if (cmd != "list") { Console.Error.WriteLine("usage: audio list | vol <0-100> | mute | micmute | default <id> | apps | appvol <name> <0-100>"); return 2; }
        float level; bool muted, micMuted = false; var vol = Volume(); vol.GetMasterVolumeLevelScalar(out level); vol.GetMute(out muted);
        try { Volume(Capture).GetMute(out micMuted); } catch (COMException) { } // no microphone
        Console.WriteLine("{\"volume\":" + (int)Math.Round(level * 100) + ",\"muted\":" + (muted ? "true" : "false")
            + ",\"micMuted\":" + (micMuted ? "true" : "false")
            + ",\"out\":" + Devices(Render) + ",\"in\":" + Devices(Capture) + "}");
        return 0;
    }
}
