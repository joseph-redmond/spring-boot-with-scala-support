{
  description = "Spring Boot development and Maven Local publishing";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-26.05";

  outputs = { self, nixpkgs }:
    let
      systems = [ "x86_64-linux" "aarch64-linux" "x86_64-darwin" "aarch64-darwin" ];
      forAllSystems = f: nixpkgs.lib.genAttrs systems (system:
        f (import nixpkgs { inherit system; }));
      publisher = pkgs: pkgs.writeShellScriptBin "publish-spring-boot" ''
        export JAVA_HOME=${pkgs.jdk25}
        export PATH="${pkgs.jdk25}/bin:${pkgs.git}/bin:${pkgs.coreutils}/bin:$PATH"
        root="$("${pkgs.git}/bin/git" rev-parse --show-toplevel)" || {
          echo "Run this command from the Spring Boot checkout." >&2
          exit 1
        }
        if [ ! -f "$root/scripts/publish-to-maven-local.sh" ]; then
          echo "The current checkout does not contain the Spring Boot publishing script." >&2
          exit 1
        fi
        exec "${pkgs.bash}/bin/bash" "$root/scripts/publish-to-maven-local.sh" "$@"
      '';
    in {
      devShells = forAllSystems (pkgs: {
        default = pkgs.mkShell {
          packages = [ pkgs.jdk25 pkgs.maven pkgs.git ];
          JAVA_HOME = "${pkgs.jdk25}";
        };
      });

      packages = forAllSystems (pkgs: {
        publish-to-maven-local = publisher pkgs;
      });

      apps = forAllSystems (pkgs: {
        publish-to-maven-local = {
          type = "app";
          program = "${publisher pkgs}/bin/publish-spring-boot";
          meta.description = "Build Spring Boot and publish to Maven Local";
        };
      });
    };
}
