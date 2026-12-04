Donut Pay Alerts - Fabric 1.21.11 (client-side mod)

BUILD
  1. Easiest: generate a template at https://fabricmc.net/develop (Minecraft 1.21.11),
     then copy src/ into it (keep its gradle wrapper and versions).
  2. Or use this folder directly: add a gradle wrapper (gradle wrapper) and run ./gradlew build
  3. The jar is in build/libs/ -> put it in .minecraft/mods with Fabric API.

TEST (no need to be paid)
  /donutalert 1m   /donutalert 100m   /donutalert 1b   /donutalert 10b   /donutalert 100b   /donutalert 1t

TIERS
  1M+   styled toast on the right (no limit, shows K/M/B/T/Q)
  100M+ + banner + fireworks
  1B+   + explosions + screen flash
  10B+  + fire + rainbow colors
  100B+ + totems, end rods, more bursts
  1T+   maximum chaos

If DonutSMP's payment message is different, edit the PAID regex in DonutPayAlerts.java.

BUILD WITHOUT INSTALLING ANYTHING (GitHub)
  1. Create a free account on github.com, then "New repository" (public).
  2. Upload ALL files of this folder (including the hidden .github folder) to it.
  3. Open the "Actions" tab -> "Build mod" -> wait for the green check.
  4. Click the run -> Artifacts -> download "donutpayalerts-jar" (zip containing the .jar).
  5. Put the jar WITHOUT "-sources" in .minecraft/mods together with Fabric API.
