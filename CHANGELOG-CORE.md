# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](http://keepachangelog.com/en/1.0.0/) and this project adheres to [Semantic Versioning](http://semver.org/spec/v2.0.0.html). 

## [17.0.2+26.3] - 2026.12.29
### Changed
- Update to Minecraft 26.3
- Removed some deprecated APIs.

## [16.0.2+26.2] - 2026.12.28

> **Note:** This version remains compatible with `curiosfabric-compat-16.0.1+26.2`.

### Fixed
- Fixed screen flickering caused by `Minecraft#setScreenAndShow` when switching to the accessory inventory page.[[Here]](https://github.com/FromtheArakiel/Curios-Fabric/commit/9a7b38d258ec6771cfed9691573212d437621ed7)

## [15.0.3+26.1.2] - 2026.12.25
### Changed
- Now this version supports both Minecraft 26.1/26.1.1/26.1.2

## [5.15.1+1.20.1] - 2026.12.25

> 🎁🎄 Merry Christmas! 🎄🎁
> **Note:** This version remains compatible with `curiosfabric-compat-5.15.0+1.20.1`.

### Fixed
- Fixed JSON data generation API bug; data now correctly placed in `curiosfabric/slots` and `curiosfabric/entities`.[[Here]](https://github.com/FromtheArakiel/Curios-Fabric/commit/62c1d4c8ebf008e4880c4d6f7903a0d864cefc18)
- Fixed an issue in `CuriosEntityManager.java` with parsing Entity Tags.[[Here]](https://github.com/FromtheArakiel/Curios-Fabric/commit/faf858bd2176a136648eb7640a2f689aa26c4004)
### Changed
- Simplified the internal implementation; the overly complex JavaService is no longer registered.[[Here]](https://github.com/FromtheArakiel/Curios-Fabric/commit/9792f22c2fa728e8f5bac7daa7397e307ca8f1c7)

## [9.7.3+1.21.1] - 2026.12.24

> **Note:** This version remains compatible with `curiosfabric-compat-9.7.2+1.21.1`.

### Fixed
- Fixed JSON data generation API bug; data now correctly placed in `curiosfabric/slots` and `curiosfabric/entities`.[[Here]](https://github.com/FromtheArakiel/Curios-Fabric/commit/c849e90068945ee42b8ba7b9d4b00701f3cc3d67)
- Fixed an issue in `CuriosEntityManager.java` with parsing Entity Tags.[[Here]](https://github.com/FromtheArakiel/Curios-Fabric/commit/c41aa5bf934563ef5b71920f2f551d08b48b747f)
### Changed
- Simplified the internal implementation; the overly complex JavaService is no longer registered.[[Here]](https://github.com/FromtheArakiel/Curios-Fabric/commit/76a2890c13ed31c86708ad905ef0f3f35ac327dd)



