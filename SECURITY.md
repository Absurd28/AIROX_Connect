# Security

AIROX Connect can control a PC from a phone, so a flaw in it matters. If you find one, please report
it privately through GitHub's
[private vulnerability reporting](https://github.com/Absurd28/AIROX_Connect/security/advisories/new)
(the **Security** tab → **Report a vulnerability**) rather than in a public issue.

Examples of what to report this way:

- pairing with a PC without the user clicking **Allow** on it, or reusing a pairing code;
- getting the app to trust a computer that is not the paired PC (the certificate pin);
- reading the phone's token for the PC, or using it from another device;
- running an action on the PC that AIRA's permission broker should have asked about, or approving a
  delete or administrator action without the phone's screen lock;
- reaching the PC's AIROX Connect service from outside the local network.

Include the app version (Android **Settings → Apps → AIROX Connect**), the phone and Android version,
the AIRUX version on the PC (`cat /etc/os-release`), the steps, and what an attacker gains. Flaws on
the PC side (`airox-connectd`) can be reported here or in
[AIRUX](https://github.com/Absurd28/AIRUX_OS/security/advisories/new).
