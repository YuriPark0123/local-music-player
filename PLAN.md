# 로컬 음악 플레이어 (Android) — 계획

## 목표
폰에 저장된 오디오 파일(mp3, m4a, flac, wav, ogg, 녹음 파일 등)을 읽어와 재생하는 개인용 앱.
앨범 아트·가사 없음. 파일 목록 중심의 단순한 UI.

## 기술 스택
| 항목 | 선택 |
|---|---|
| 언어 / UI | Kotlin + Jetpack Compose (Material 3, 다크 테마) |
| 재생 엔진 | AndroidX Media3 ExoPlayer + `MediaSessionService` (백그라운드 재생, 알림·잠금화면 컨트롤, 이어폰 버튼) |
| 파일 목록 | `MediaStore.Audio` 쿼리 (이름, 경로, 크기, 수정일, 재생시간) |
| 플레이리스트 저장 | Room (SQLite) |
| 설정 저장 | DataStore (정렬 기준/방향, 반복 모드, 셔플, 마지막 재생 위치) |
| SDK | minSdk 26 (Android 8.0), target/compileSdk 35 |
| 권한 | `READ_MEDIA_AUDIO` (Android 13+), `READ_EXTERNAL_STORAGE` (12 이하), `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` |

## 화면
1. **전체 곡** — 오디오 파일 목록, 정렬 바, 검색, 하단 미니 플레이어
2. **정렬 시트** — 기준(이름 / 수정한 날짜 / 파일 크기 / 재생 시간) + 방향(오름차순 / 내림차순)
3. **재생 화면** — 파일 정보, 시크바, 이전/재생/다음, 셔플, 반복(끔 → 전체 반복 → 한 곡 반복), 다음 곡 미리보기
4. **플레이리스트 목록** — 새로 만들기, 이름 변경, 삭제
5. **플레이리스트 상세** — 재생/셔플, 곡 추가, 곡 삭제, 드래그로 순서 변경
6. **선택 모드 + 플레이리스트에 추가** — 곡을 길게 눌러 여러 곡 선택 → 플레이리스트에 추가

## 기능 목록
### 1단계 (MVP) — 구현 완료, 폰 테스트 대기
- 권한 요청 → MediaStore에서 오디오 파일 목록 로드 (알림음·벨소리·알람 제외, 녹음 파일 포함), 새로고침 버튼
- 정렬: 이름 / 수정한 날짜 / 파일 크기 / 재생 시간 × 오름·내림차순, 선택 상태 저장
- 재생 / 일시정지 / 이전 / 다음 / 시크
- 반복 모드: 끔, 전체 반복, 한 곡 반복 / 셔플
- 백그라운드 재생 + 알림 컨트롤, 이어폰 분리 시 일시정지
- 하단 미니 플레이어 ↔ 재생 화면

### 2단계 — 구현 완료, 폰 테스트 대기
- 커스텀 플레이리스트: 생성, 이름 변경, 삭제
- 곡 추가(여러 곡 선택), 곡 삭제, 드래그로 순서 변경
- 플레이리스트 안에서도 같은 정렬 옵션 + "사용자 지정 순서"

### 3단계 — 구현 완료, 폰 테스트 대기
- 파일명 검색 (자음만 입력하면 초성 검색, 예: ㅅㅂ → 새벽 산책)
- 폴더 탭: 폴더별 보기·재생, 폴더 숨기기/다시 표시 (숨긴 폴더 곡은 전체 곡·검색에서 빠지고 플레이리스트에는 남음)
- 마지막 재생 목록·곡·위치 복원 (재생 서비스가 5초마다 저장, 앱 시작 시 일시정지 상태로 불러옴)
- 재생 속도 0.5~2배 (음 높이 유지), 10초 앞/뒤 이동

## 데이터 모델
- `Song` (MediaStore에서 읽기 전용): id, title(파일명), path, size, dateModified, duration, mimeType
- `Playlist` (Room): id, name, createdAt
- `PlaylistSong` (Room): playlistId, songId, position

## 빌드 · 설치
- 저장소: github.com/YuriPark0123/local-music-player (비공개). 단계마다 `stageN_<이름>/` 폴더에 그 단계까지의 전체 프로젝트를 둔다 (stage1_basic, stage2_playlist …)
- 빌드: 해당 단계 폴더에서 `export ANDROID_HOME=/opt/android-sdk; ./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk` (디버그 키 서명)
- 설치 파일은 `stageN_<이름>/apk/LocalMusic-<버전>.apk` 로 함께 올린다
- APK를 폰으로 옮겨 설치(출처를 알 수 없는 앱 허용), 또는 같은 PC에 폰을 USB 연결해 `adb install`

## 주의사항
- 단계 폴더는 서로 독립된 프로젝트이며 패키지명이 같아서, 새 단계 APK를 설치하면 이전 단계를 덮어쓰고 데이터(설정·플레이리스트)는 유지된다.
- 서버에 GPU 에뮬레이터를 따로 두지 않으므로 실제 동작 확인은 사용자 폰에서 진행한다.
- 곡 식별은 MediaStore id 기준이라, 파일을 옮기거나 이름을 바꾸면 플레이리스트에서 빠질 수 있다 → 2단계에서 "폴더/파일명" 보조 키로 다시 찾도록 했다. 파일 이름까지 바뀌면 찾지 못하고 "찾을 수 없는 파일"로 숨겨진다.
- "시간 순"은 파일의 수정한 날짜(`DATE_MODIFIED`) 기준으로 해석했다. 추가된 날짜(`DATE_ADDED`)가 더 맞으면 기준만 바꾸면 된다.
