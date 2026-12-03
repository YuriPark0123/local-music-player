# 내 음악 — 로컬 음악 플레이어 (Android)

폰에 저장된 오디오 파일(음악·녹음)을 재생하는 개인용 Android 앱. 앨범 아트·가사 없이 파일 목록 중심.

전체 계획: [PLAN.md](PLAN.md)

## 단계별 폴더
각 폴더는 그 단계까지의 기능이 들어간 독립된 Android 프로젝트이며, `apk/`에 설치 파일이 있다.

| 폴더 | 내용 |
|---|---|
| [stage1_basic](stage1_basic) | 파일 목록, 정렬(이름/날짜/크기/재생 시간 × 오름·내림), 재생 컨트롤, 반복(끔/전체/한 곡), 셔플, 백그라운드 재생 |
| [stage2_playlist](stage2_playlist) | 1단계 + 플레이리스트 생성·이름 변경·삭제, 여러 곡 선택해 추가, 곡 빼기(실행 취소), 끌어서 순서 변경, 플레이리스트별 정렬 |

## 빌드
```bash
cd stage2_playlist   # 최신 단계
echo "sdk.dir=/path/to/android-sdk" > local.properties
./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk
```
요구 사항: JDK 17, Android SDK 35. 최소 Android 8.0.
