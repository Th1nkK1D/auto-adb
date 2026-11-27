{
  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";

  outputs = { nixpkgs, ... }:
    let
      pkgs = import nixpkgs {
        system = "x86_64-linux";
        config = { allowUnfree = true; android_sdk.accept_license = true; };
      };
      buildTools = "36.0.0";
      sdk = (pkgs.androidenv.composeAndroidPackages {
        platformVersions = [ "36" ];
        buildToolsVersions = [ buildTools ];
      }).androidsdk;
      sdkRoot = "${sdk}/libexec/android-sdk";
    in {
      devShells.x86_64-linux.default = pkgs.mkShell {
        packages = [ sdk pkgs.gradle pkgs.jdk17 ];
        ANDROID_HOME = sdkRoot;
        GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${sdkRoot}/build-tools/${buildTools}/aapt2";
      };
    };
}
