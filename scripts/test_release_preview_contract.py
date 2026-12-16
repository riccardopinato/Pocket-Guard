"""Fail closed if release Pro preview bypass is reintroduced (source-only check)."""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
GRADLE = ROOT / "app/build.gradle.kts"

class ReleasePreviewTests(unittest.TestCase):
    def test_release_explicitly_disables_pro_preview(self):
        source = GRADLE.read_text(encoding="utf-8")
        # No defaultConfig flag: a default true would enable all build variants.
        default = source.split("defaultConfig {", 1)[1].split("signingConfigs {", 1)[0]
        self.assertNotIn("PRELAUNCH_PRO_PREVIEW", default)
        build_types = source.split("buildTypes {", 1)[1].split("compileOptions {", 1)[0]
        debug = build_types.split("debug {", 1)[1].split("release {", 1)[0]
        release = build_types.split("release {", 1)[1]
        self.assertIn('providers.gradleProperty("pockaraProPreview").orNull == "true"', debug)
        self.assertRegex(debug, r'buildConfigField\("boolean",\s*"PRELAUNCH_PRO_PREVIEW",\s*preview\.toString\(\)\)')
        self.assertRegex(release, r'buildConfigField\("boolean",\s*"PRELAUNCH_PRO_PREVIEW",\s*"false"\)')
        self.assertEqual(source.count('buildConfigField("boolean", "PRELAUNCH_PRO_PREVIEW"'), 2)
        billing = (ROOT / "app/src/main/java/com/riccardopinato/pocketguard/billing/BillingRepository.kt").read_text(encoding="utf-8")
        self.assertIn("BuildConfig.PRELAUNCH_PRO_PREVIEW", billing)

if __name__ == "__main__":
    unittest.main()
