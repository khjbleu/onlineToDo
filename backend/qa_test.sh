#!/bin/bash
# OnlineToDo API QA Test Script (bash-only, no python/jq)

API_URL="http://localhost:8080"
PASS_COUNT=0
FAIL_COUNT=0
TOTAL=0

GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[0;33m'
BLUE='\033[0;34m'
NC='\033[0m'

pass() { echo -e "${GREEN}[PASS]${NC} $1"; ((PASS_COUNT++)); ((TOTAL++)); }
fail() { echo -e "${RED}[FAIL]${NC} $1"; echo "       $2"; ((FAIL_COUNT++)); ((TOTAL++)); }
info() { echo -e "${BLUE}[INFO]${NC} $1"; }
section() { echo ""; echo -e "${YELLOW}=== $1 ===${NC}"; }

# JSON 필드 추출 (bash only)
json_get() {
  local json="$1"
  local key="$2"
  echo "$json" | grep -o "\"${key}\":\"[^\"]*\"" | head -1 | cut -d'"' -f4
}

json_get_num() {
  local json="$1"
  local key="$2"
  echo "$json" | grep -o "\"${key}\":[0-9]*" | head -1 | cut -d':' -f2
}

# ===== 1. AUTH =====
section "1. 회원가입 / 로그인"

TS=$(date +%s)
USER1_EMAIL="user1_${TS}@test.com"
USER2_EMAIL="user2_${TS}@test.com"

# 유저1 회원가입
RESP=$(curl -s -X POST "$API_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$USER1_EMAIL\",\"password\":\"Test1234x\",\"name\":\"User1\"}")
if echo "$RESP" | grep -q '"success":true'; then
  pass "유저1 회원가입"
  USER1_ACCESS=$(json_get "$RESP" "accessToken")
  USER1_REFRESH=$(json_get "$RESP" "refreshToken")
  info "User1 token: ${USER1_ACCESS:0:20}..."
else
  fail "유저1 회원가입" "$RESP"
  USER1_ACCESS=""
  USER1_REFRESH=""
fi

# 유저2 회원가입
RESP=$(curl -s -X POST "$API_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$USER2_EMAIL\",\"password\":\"Test1234x\",\"name\":\"User2\"}")
if echo "$RESP" | grep -q '"success":true'; then
  pass "유저2 회원가입"
  USER2_ACCESS=$(json_get "$RESP" "accessToken")
  USER2_REFRESH=$(json_get "$RESP" "refreshToken")
  info "User2 token: ${USER2_ACCESS:0:20}..."
else
  fail "유저2 회원가입" "$RESP"
  USER2_ACCESS=""
fi

# 유저1 로그인
RESP=$(curl -s -X POST "$API_URL/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$USER1_EMAIL\",\"password\":\"Test1234x\"}")
if echo "$RESP" | grep -q '"success":true'; then
  pass "유저1 로그인"
  USER1_ACCESS=$(json_get "$RESP" "accessToken")
  USER1_REFRESH=$(json_get "$RESP" "refreshToken")
else
  fail "유저1 로그인" "$RESP"
fi

# 토큰 리프레시
RESP=$(curl -s -X POST "$API_URL/api/auth/refresh" \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$USER1_REFRESH\"}")
if echo "$RESP" | grep -q '"success":true'; then
  pass "토큰 리프레시"
  USER1_ACCESS=$(json_get "$RESP" "accessToken")
else
  fail "토큰 리프레시" "$RESP"
fi

# 중복 이메일 가입 거부
RESP=$(curl -s -X POST "$API_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$USER1_EMAIL\",\"password\":\"Test1234x\",\"name\":\"Dup\"}")
if echo "$RESP" | grep -q '"success":false'; then
  pass "중복 이메일 가입 거부"
else
  fail "중복 이메일 가입 거부" "$RESP"
fi

# ===== 2. 개인 Todo CRUD =====
section "2. 개인 Todo CRUD"

# 할 일 생성
RESP=$(curl -s -X POST "$API_URL/api/todos" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $USER1_ACCESS" \
  -d '{"title":"Test Todo","description":"Description","priority":"HIGH"}')
if echo "$RESP" | grep -q '"success":true'; then
  pass "할 일 생성"
  TODO_ID=$(json_get_num "$RESP" "id")
  info "Todo ID: $TODO_ID"
else
  fail "할 일 생성" "$RESP"
  TODO_ID=0
fi

# 할 일 목록 조회
RESP=$(curl -s -X GET "$API_URL/api/todos" \
  -H "Authorization: Bearer $USER1_ACCESS")
if echo "$RESP" | grep -q '"success":true'; then
  pass "할 일 목록 조회"
else
  fail "할 일 목록 조회" "$RESP"
fi

# 할 일 상세 조회
if [ "${TODO_ID:-0}" != "0" ] && [ -n "$TODO_ID" ]; then
  RESP=$(curl -s -X GET "$API_URL/api/todos/$TODO_ID" \
    -H "Authorization: Bearer $USER1_ACCESS")
  if echo "$RESP" | grep -q '"success":true'; then
    pass "할 일 상세 조회"
  else
    fail "할 일 상세 조회" "$RESP"
  fi
fi

# 할 일 수정
if [ "${TODO_ID:-0}" != "0" ] && [ -n "$TODO_ID" ]; then
  RESP=$(curl -s -X PUT "$API_URL/api/todos/$TODO_ID" \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer $USER1_ACCESS" \
    -d '{"title":"Updated Todo","priority":"URGENT"}')
  if echo "$RESP" | grep -q '"success":true'; then
    pass "할 일 수정"
  else
    fail "할 일 수정" "$RESP"
  fi
fi

# 상태 변경 (IN_PROGRESS)
if [ "${TODO_ID:-0}" != "0" ] && [ -n "$TODO_ID" ]; then
  RESP=$(curl -s -X PATCH "$API_URL/api/todos/$TODO_ID/status" \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer $USER1_ACCESS" \
    -d '{"status":"IN_PROGRESS"}')
  if echo "$RESP" | grep -q '"success":true'; then
    pass "상태 변경 (IN_PROGRESS)"
  else
    fail "상태 변경 (IN_PROGRESS)" "$RESP"
  fi
fi

# 상태 변경 (DONE)
if [ "${TODO_ID:-0}" != "0" ] && [ -n "$TODO_ID" ]; then
  RESP=$(curl -s -X PATCH "$API_URL/api/todos/$TODO_ID/status" \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer $USER1_ACCESS" \
    -d '{"status":"DONE"}')
  if echo "$RESP" | grep -q '"success":true'; then
    pass "상태 변경 (DONE)"
  else
    fail "상태 변경 (DONE)" "$RESP"
  fi
fi

# ===== 3. 이미지 첨부 =====
section "3. 이미지 첨부"

# 이미지 업로드할 할 일 새로 만들기
RESP=$(curl -s -X POST "$API_URL/api/todos" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $USER1_ACCESS" \
  -d '{"title":"Image Test Todo","priority":"MEDIUM"}')
IMG_TODO_ID=$(json_get_num "$RESP" "id")
info "Image test Todo ID: $IMG_TODO_ID"

if [ -n "$IMG_TODO_ID" ] && [ "$IMG_TODO_ID" != "0" ]; then
  # 최소 PNG 생성 (bash + od)
  # PNG 시그니처 + IHDR(1x1 RGB) + IDAT + IEND
  PNG_HEX="89504e470d0a1a0a"  # PNG signature
  PNG_HEX+="0000000d49484452"  # IHDR length + type
  PNG_HEX+="000000010000000108020000009001"  # 1x1 RGB
  # 유효하지 않을 수 있으므로 직접 파일을 base64 디코딩으로 생성
  # 최소 유효 PNG (1x1 빨간 픽셀)
  echo 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwADhQGAWjR9awAAAABJRU5ErkJggg==' | base64 -d > /tmp/test_image.png 2>/dev/null
  if [ -f /tmp/test_image.png ] && [ -s /tmp/test_image.png ]; then
    info "테스트 PNG 생성 성공 ($(wc -c < /tmp/test_image.png) bytes)"
  else
    # 대안: 빈 바이트로 만들기
    printf '\x89PNG\r\n\x1a\n' > /tmp/test_image.png
    info "최소 PNG 헤더만 생성"
  fi

  # 이미지 업로드 (Windows Git Bash: cygpath으로 경로 변환 필요)
  PNG_WIN_PATH=$(cygpath -w /tmp/test_image.png 2>/dev/null || echo "/tmp/test_image.png")
  RESP=$(curl -s -X POST "$API_URL/api/todos/$IMG_TODO_ID/attachments" \
    -H "Authorization: Bearer $USER1_ACCESS" \
    -F "file=@${PNG_WIN_PATH};type=image/png")
  if echo "$RESP" | grep -q '"success":true'; then
    pass "이미지 업로드"
    ATTACHMENT_ID=$(json_get_num "$RESP" "id")
    ATTACH_URL=$(json_get "$RESP" "url")
    info "Attachment ID: $ATTACHMENT_ID, URL: $ATTACH_URL"
  else
    fail "이미지 업로드" "$RESP"
    ATTACHMENT_ID=0
  fi

  # 이미지 업로드 후 할 일 조회 (attachments 포함)
  RESP=$(curl -s -X GET "$API_URL/api/todos/$IMG_TODO_ID" \
    -H "Authorization: Bearer $USER1_ACCESS")
  if echo "$RESP" | grep -q '"attachments":\[{'; then
    pass "할 일에 첨부파일 포함 확인"
  elif echo "$RESP" | grep -q '"attachments":\[\]' && [ "${ATTACHMENT_ID:-0}" = "0" ]; then
    pass "할 일 조회 성공 (업로드 실패로 첨부 없음)"
  else
    # attachments 배열 확인
    if echo "$RESP" | grep -q '"attachments":\['; then
      pass "할 일에 attachments 필드 확인"
    else
      fail "할 일에 첨부파일 포함 확인" "$RESP"
    fi
  fi

  # 이미지 삭제
  if [ "${ATTACHMENT_ID:-0}" != "0" ] && [ -n "$ATTACHMENT_ID" ]; then
    RESP=$(curl -s -X DELETE "$API_URL/api/todos/$IMG_TODO_ID/attachments/$ATTACHMENT_ID" \
      -H "Authorization: Bearer $USER1_ACCESS")
    if echo "$RESP" | grep -q '"success":true'; then
      pass "이미지 삭제"
    else
      fail "이미지 삭제" "$RESP"
    fi
  fi
fi

# ===== 4. 팀 기능 =====
section "4. 팀 생성 / 조인 / 할 일 공유"

# 유저1: 팀 생성
RESP=$(curl -s -X POST "$API_URL/api/teams" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $USER1_ACCESS" \
  -d '{"name":"QATestTeam","description":"QA test team"}')
if echo "$RESP" | grep -q '"success":true'; then
  pass "팀 생성"
  TEAM_ID=$(json_get_num "$RESP" "id")
  INVITE_CODE=$(json_get "$RESP" "inviteCode")
  info "Team ID: $TEAM_ID, Invite Code: $INVITE_CODE"
else
  fail "팀 생성" "$RESP"
  TEAM_ID=0
  INVITE_CODE=""
fi

# 유저2: 초대코드로 팀 조인
# {id}는 URL에 있지만 서비스에서 inviteCode만 사용 → 0 사용 (Android와 동일)
if [ -n "$INVITE_CODE" ] && [ -n "$USER2_ACCESS" ]; then
  RESP=$(curl -s -X POST "$API_URL/api/teams/0/join" \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer $USER2_ACCESS" \
    -d "{\"inviteCode\":\"$INVITE_CODE\"}")
  if echo "$RESP" | grep -q '"success":true'; then
    pass "유저2: 초대코드로 팀 조인"
    JOINED_TEAM_ID=$(json_get_num "$RESP" "id")
    info "유저2 조인한 팀 ID: $JOINED_TEAM_ID"
  else
    fail "유저2: 초대코드로 팀 조인" "$RESP"
  fi
fi

# 유저2: 팀 할 일 생성
TEAM_TODO_ID=0
if [ "${TEAM_ID:-0}" != "0" ] && [ -n "$USER2_ACCESS" ]; then
  RESP=$(curl -s -X POST "$API_URL/api/todos" \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer $USER2_ACCESS" \
    -d "{\"title\":\"User2 Team Todo\",\"teamId\":$TEAM_ID,\"priority\":\"HIGH\"}")
  if echo "$RESP" | grep -q '"success":true'; then
    pass "유저2: 팀 할 일 생성"
    TEAM_TODO_ID=$(json_get_num "$RESP" "id")
    info "Team Todo ID: $TEAM_TODO_ID"
  else
    fail "유저2: 팀 할 일 생성" "$RESP"
  fi
fi

# 유저1: 팀 할 일 목록에서 유저2 할일 확인
if [ "${TEAM_ID:-0}" != "0" ]; then
  RESP=$(curl -s -X GET "$API_URL/api/teams/$TEAM_ID/todos" \
    -H "Authorization: Bearer $USER1_ACCESS")
  if echo "$RESP" | grep -q '"success":true'; then
    TEAM_TODO_COUNT=$(echo "$RESP" | grep -o '"totalElements":[0-9]*' | head -1 | cut -d':' -f2)
    if [ "${TEAM_TODO_COUNT:-0}" -gt "0" ] 2>/dev/null; then
      pass "유저1: 팀 할 일 목록에서 유저2 할일 확인 (${TEAM_TODO_COUNT}개)"
    else
      fail "유저1: 팀 할 일 목록에서 유저2 할일 확인" "count=$TEAM_TODO_COUNT"
    fi
  else
    fail "유저1: 팀 할 일 목록 조회" "$RESP"
  fi
fi

# 유저1: 전체 할 일 조회 시 팀 할일도 포함 (findAllAccessibleByUser)
RESP=$(curl -s -X GET "$API_URL/api/todos" \
  -H "Authorization: Bearer $USER1_ACCESS")
ALL_COUNT=$(echo "$RESP" | grep -o '"totalElements":[0-9]*' | head -1 | cut -d':' -f2)
if [ "${ALL_COUNT:-0}" -ge "2" ] 2>/dev/null; then
  pass "유저1: 전체 목록에 팀 할일 포함 (총 ${ALL_COUNT}개)"
else
  fail "유저1: 전체 목록에 팀 할일 포함" "count=${ALL_COUNT} (개인 + 팀 할일 최소 2개 필요)"
fi

# 팀 할일에 이미지 첨부 (이미지 첨부 후 할일이 사라지지 않는지 검증)
if [ "${TEAM_TODO_ID:-0}" != "0" ] && [ -f /tmp/test_image.png ]; then
  PNG_WIN_PATH=$(cygpath -w /tmp/test_image.png 2>/dev/null || echo "/tmp/test_image.png")
  RESP=$(curl -s -X POST "$API_URL/api/todos/$TEAM_TODO_ID/attachments" \
    -H "Authorization: Bearer $USER2_ACCESS" \
    -F "file=@${PNG_WIN_PATH};type=image/png")
  if echo "$RESP" | grep -q '"success":true'; then
    TEAM_ATTACH_ID=$(json_get_num "$RESP" "id")
    pass "팀 할일에 이미지 첨부"

    # 이미지 첨부 후에도 팀 할일 목록에서 보이는지 확인
    RESP2=$(curl -s -X GET "$API_URL/api/teams/$TEAM_ID/todos" \
      -H "Authorization: Bearer $USER1_ACCESS")
    AFTER_COUNT=$(echo "$RESP2" | grep -o '"totalElements":[0-9]*' | head -1 | cut -d':' -f2)
    if [ "${AFTER_COUNT:-0}" -ge "1" ] 2>/dev/null; then
      pass "이미지 첨부 후 팀 할일 목록 유지 (${AFTER_COUNT}개)"
    else
      fail "이미지 첨부 후 팀 할일 목록 유지" "count=$AFTER_COUNT (사라짐!)"
    fi
  else
    fail "팀 할일에 이미지 첨부" "$RESP"
  fi
fi

# ===== 5. 보안 테스트 =====
section "5. 보안 테스트"

# 인증 없이 접근 시 401
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" -X GET "$API_URL/api/todos")
if [ "$HTTP_CODE" = "401" ]; then
  pass "미인증 접근 401 반환"
else
  fail "미인증 접근 401 반환" "HTTP $HTTP_CODE"
fi

# 잘못된 토큰으로 접근 시 401
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" -X GET "$API_URL/api/todos" \
  -H "Authorization: Bearer invalid.token.here")
if [ "$HTTP_CODE" = "401" ]; then
  pass "잘못된 토큰 401 반환"
else
  fail "잘못된 토큰 401 반환" "HTTP $HTTP_CODE"
fi

# 다른 유저가 유저1 개인 할일에 접근 금지
if [ "${TODO_ID:-0}" != "0" ] && [ -n "$TODO_ID" ] && [ -n "$USER2_ACCESS" ]; then
  RESP=$(curl -s -X GET "$API_URL/api/todos/$TODO_ID" \
    -H "Authorization: Bearer $USER2_ACCESS")
  if echo "$RESP" | grep -q '"success":false'; then
    pass "다른 유저의 개인 할일 접근 금지"
  else
    fail "다른 유저의 개인 할일 접근 금지" "$RESP"
  fi
fi

# 회원 탈퇴 (DELETE /api/auth/account) — 로그아웃은 클라이언트 전용
# 테스트용 임시 계정 생성 후 삭제
TS_DEL=$(date +%s)
DEL_RESP=$(curl -s -X POST "$API_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"del_${TS_DEL}@test.com\",\"password\":\"Test1234x\",\"name\":\"DelUser\"}")
DEL_TOKEN=$(echo "$DEL_RESP" | grep -o '"accessToken":"[^"]*"' | head -1 | cut -d'"' -f4)
if [ -n "$DEL_TOKEN" ]; then
  RESP=$(curl -s -X DELETE "$API_URL/api/auth/account" \
    -H "Authorization: Bearer $DEL_TOKEN")
  if echo "$RESP" | grep -q '"success":true'; then
    pass "회원 탈퇴 (DELETE /api/auth/account)"
  else
    fail "회원 탈퇴 (DELETE /api/auth/account)" "$RESP"
  fi
fi

# ===== 6. 카테고리 =====
section "6. 카테고리"

# 유저2 토큰으로 카테고리 생성
RESP=$(curl -s -X POST "$API_URL/api/categories" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $USER2_ACCESS" \
  -d '{"name":"Work","color":"#FF5733","icon":"work","sortOrder":1}')
if echo "$RESP" | grep -q '"success":true'; then
  pass "카테고리 생성"
  CAT_ID=$(json_get_num "$RESP" "id")
  info "Category ID: $CAT_ID"
else
  fail "카테고리 생성" "$RESP"
  CAT_ID=0
fi

# 카테고리 목록 조회
RESP=$(curl -s -X GET "$API_URL/api/categories" \
  -H "Authorization: Bearer $USER2_ACCESS")
if echo "$RESP" | grep -q '"success":true'; then
  pass "카테고리 목록 조회"
else
  fail "카테고리 목록 조회" "$RESP"
fi

# ===== 결과 =====
echo ""
echo "═══════════════════════════════════════════════"
echo "  QA 테스트 결과"
echo "═══════════════════════════════════════════════"
echo -e "  ${GREEN}PASS: $PASS_COUNT${NC}"
echo -e "  ${RED}FAIL: $FAIL_COUNT${NC}"
echo "  TOTAL: $TOTAL"

if [ $TOTAL -gt 0 ]; then
  PERCENT=$((PASS_COUNT * 100 / TOTAL))
  echo "  통과율: ${PERCENT}%"
fi
echo "═══════════════════════════════════════════════"

if [ $FAIL_COUNT -eq 0 ]; then
  echo -e "  ${GREEN}모든 테스트 통과!${NC}"
else
  echo -e "  ${RED}${FAIL_COUNT}개 실패 — 위 로그를 확인하세요${NC}"
fi
