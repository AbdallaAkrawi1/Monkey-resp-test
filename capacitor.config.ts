import type { CapacitorConfig } from "@capacitor/cli";

const config: CapacitorConfig = {
  appId: "com.fueltracker.app",
  appName: "Fuel Tracker",
  webDir: "dist",
  android: {
    // The background-location foreground service needs a stable package
    // structure; keep this in sync with android/app/build.gradle applicationId.
  }
};

export default config;
