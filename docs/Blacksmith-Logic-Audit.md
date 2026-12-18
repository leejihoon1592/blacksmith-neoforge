# Blacksmith 독립 구현 대조표

2026-12-17 · [역기획서와 동일한 로컬 작업본](Blacksmith-Reverse-Design.md) · 조사 전용

비교 단위는 같은 입력, 판정, 결과다. 문자열이 비슷한지만 보지 않고 등록·화면·서버 처리·저장·리소스 사이에서 같은 결정을 몇 번 내리는지 추적했다. 아래의 **관찰**은 코드에서 확인한 사실, **위험**은 확인이 필요한 결과, **권장**은 현 동작을 보존하기 위한 선택지다. 수정이나 재현 테스트를 수행한 목록으로 읽지 않는다.

## 1. 먼저 재현할 두 가지

### A. 합금로는 출탕구를 검사하지만 변경 알림에서 놓칠 수 있다

- **관찰** — `alloy/AlloyFurnaceBlock.structureProblem`은 정면 특정 자리에 `SmeltingBlocks.isOutlet`으로 방향을 확인한다. `AlloyFurnaceEntity.structureProblem`은 검사를 캐시한다. `mixin/LevelChunkMixin`은 교체 전후 블록 종류가 다를 때만 호출한다. 그 다음 `AlloyTrial.isStructurePart`의 대상은 벽돌·도가니·풀무구멍·화로다. 출탕구는 빠져 있다.
- **위험** — 벽돌 → 출탕구는 이전 벽돌 덕분에 통지된다. 출탕구 → 공기와 공기 → 출탕구는 두 상태 모두 필터 밖이다. 같은 블록의 방향 변경도 첫 단계에서 제외된다. 다른 변경이 없으면 이전 구조 판정이 남을 수 있다. 수도꼭지 자체의 지지 검사도 있으므로 실제 배출 성공까지 단정하지 않는다.
- **재현** — 한 청크에 구조를 완성하고 GUI를 열어 판정을 저장한다. 출탕구만 제거하고 GUI·배치 진행·`structureDirty`를 확인한다. 반대로 빈칸인 상태에서 실패 결과를 캐시한 뒤 출탕구만 넣는다. 다른 벽돌을 교체해 재검사한 결과와 비교한다. 청크 경계와 네 방향에서도 반복한다.
- **권장** — 판정에 쓰는 블록 종류와 방향 속성만 같은 기준으로 변경 감지에 포함한다. 전체 월드의 모든 블록 상태 변경마다 주변을 탐색하면 비용이 커진다. `AlloyTrial.onStructureBlockChanged`의 후보 범위는 7×7×3이다.

### B. 제작 칸 수·스탯 가중치·공식 버전이 다른 규칙을 쓴다

`ForgingPattern.load`는 5×5 JSON의 `#`를 점유 칸으로 읽는다. `DaggerStyle.ingotCount`는 부품 종류와 슬롯 번호를 보고 다시 값을 정한다. `DaggerStats.apply`는 도끼 계산을 따로 수행하고 대형 무기 부속에 추가 보정한다. **실제 제작 패턴과 비교한 대상은 공격·무게 산식의 count다.** 치명타 전용 계수는 별개다.

| 패턴 경로 | 파일 수 | 도안 칸 | 계산 가중치 | 근거 |
|---|---:|---:|---:|---|
| `short_sword/grip` | 18 | 2 | 1 | 숏소드 기본 분기 |
| `short_sword/pommel` | 18 | 2 | 1 | 숏소드 기본 분기 |
| `ultra_great_sword/guard` | 12 | 7 | 6 | 특대검의 날 이외 일괄값 |
| `mace/head` | 8 | 7 | 6 | 한손 둔기 머리 |
| `two_handed_axe/head` | 6 | 13 | 11 | 완성품이 양손 도끼일 때 `axeFormula` |

위 다섯 묶음은 62개 경로다. 이는 불일치가 관찰되는 리소스 수이며 버그 수가 아니다. 비교 대조군으로 대검은 날·가드·그립·폼멜 6/4/4/3, 양손 둔기 머리는 10, 한손 도끼 머리는 7로 일치한다. 장창용 그립과 폼멜은 도안이 각각 4칸이다. 양손 둔기·도끼의 부속 가중치는 그립 5, 폼멜 6으로 추가 보정된다. 한손 둔기의 실제 창 부속은 `partCategory`가 창으로 분류하므로 둔기 분기의 기본 부속값 3으로 읽으면 안 된다.

- **추가 결합** — `DaggerStats.formulaVersion`은 도끼의 `headIngots == 11`이면 버전 4, 그 외에는 3이다. 11을 13으로만 고치면 양손 도끼의 판정 버전이 3으로 내려간다. `updateLegacyStats`는 저장 버전이 판정 버전 이상이면 건너뛴다. 신규와 기존 무기의 계산이 달라질 수 있다.
- **같은 결과물** — `DaggerStyle.forgedPart`는 한손·양손 도끼 머리 경로를 모두 `AXE_HEAD`로 반환한다. `AssemblyFamily`도 양쪽의 머리 그룹을 axe로 본다. 제작 출처와 조립 결과가 항상 일치한다고 가정할 수 없다.
- **재현** — 동일 재료·등급으로 각 도안의 머리를 만든 뒤 한손·양손 양쪽 조립대 선택에서 교차 장착 여부를 확인한다. `CONTAINER`의 부품, `WeaponWeight`, `WeaponFormulaVersion`, 공격·공속·치명타를 저장하고 재접속·분해·재조립 후 비교한다.
- **권장** — 먼저 버전과 수량의 의존을 분리한다. 제작 칸, 능력치 가중치, 치명타 계수를 각자 이름 있는 값으로 둔다. 두 수치가 같아야 한다는 결정 전에는 현재 밸런스를 유지한다.

## 2. 같은 판단을 다른 코드가 반복하는 곳

| 영역 | 독립 구현 근거 | 동작을 보존하는 정리 경계 |
|---|---|---|
| 완성 무기 판별 | `DaggerStyle.isForgedWeapon`은 등록 객체, `DaggerModels`는 11개 문자열 목록, `ForgingScreen.registerItemColors`는 다시 등록 객체를 열거 | 공통 무기 목록에서 모델·색상 등록 대상을 파생한다. 클라이언트 모델 클래스는 공용 서버 코드에서 참조하지 않는다. |
| 무기 분류 | `DaggerStats.axeFormula`는 레지스트리 경로, `formula`는 완성품과 날 분류, `AssemblyFamily.ofWeapon`은 공급자 비교 | 완성품 ID와 부품 그룹을 구분한다. 도끼 양손 여부는 머리만으로 결정할 수 없다. |
| 부속 표시 | `BlueprintScreen.fittingCategory`와 `AssemblyFamily.partLabel`이 둔기·도끼의 단창/장창 부속 표기를 독립 결정 | 표시 기준만 공유한다. 실제 `AssemblyMenu.partGroup`은 두 창을 spear로 합치므로 표기를 장착 제한으로 바꾸지 않는다. |
| 조립 외형 | `DaggerModels.fitHeavyMaceFitting`과 `fitSpearPart`가 원본 시작점 −0.045/0.245, 길이 1.45/0.87을 각각 계산 | 원본 치수만 공유한다. 대형 무기의 폭·이음새와 장창의 전후 연장은 유지한다. |
| 단조 결과 위치 | `ForgingAnvilBlock.finishStrike`가 창 손잡이와 대검 날에 같은 행 중앙 계산을 따로 둔다 | 행 중앙과 열 중앙 계산만 `ForgingGrid` 기준으로 검증한다. 대검 가드는 열 중앙이다. |
| 재료 저장 | `AnvilAssemblyRecipe.material`, `ForgingMaterial.collect`, `AlloyTrialMenu.castingData`가 다섯 물성과 Weight·Difficulty·온도·Color를 별도 기록 | 공통 태그 쓰기만 공유한다. 순금속 팔레트, 혼합 평균, 합금 보너스 전후 값, Material/BonusPercent는 각각 유지한다. |
| 단조 온도 | `MaterialTooltips`와 `MaterialPhysics`가 70/90% 계산과 10도 올림을 중복 구현 | 녹는점을 받는 순수 계산만 공유한다. 툴팁은 미확인 연구값을 숨겨야 한다. |
| 시간 환산 | `ResearchData.component`, `SmeltingFurnaceEntity.duration`, `AlloyTrialMenu`가 초×20 반올림을 별도 구현 | 연구 쪽에만 최소 1틱 보정이 없다. 0.01초 경계값을 테스트하고 반올림 규칙을 정한다. |
| 광물 식별 | `ResearchData.sampleMetalId`는 채광 조각 및 등록 금속을 확인하고 `SmeltingFurnaceEntity.isRawOre`는 raw_ 접두사와 블록 제외로 판단 | ID 파싱만 재사용한다. 채광 조각을 생산용 용해로가 처리한다고 간주하면 안 된다. |
| 가열·냉각 | `SmeltingFurnaceEntity.tick`과 `AlloyFurnaceEntity.tick`은 +10과 5틱당 −1을 따로 구현한다. 구조가 깨지면 전자는 목표 0, 후자는 잔여 연소 중 목표 유지 | 다음 온도 계산만 분리한다. 구조 파손 시 연소·진행 정책은 같은 조건으로 재현 후 결정한다. |
| 연료 처리 | 연구 메뉴와 `ResearchBlockEntity`는 바닐라 연소 시간, 화로와 단조화덕은 `SmeltingFuel`의 코크스 태그 대체 시간을 쓴다 | 일반 연료, 바닐라 연소 시간 없는 코크스, 용기가 남는 연료로 비교한다. 연구로의 별도 열 모델은 유지한다. |
| 출탕 처리 | `FaucetBlock.tick`의 일반 금속은 내부 부피 단위, `AlloyCasting.pourThroughFaucet`은 배출된 주괴 개수로 반환한다 | 대상 틀 검사와 성공 시 한 번만 차감하는 조건을 검증한다. 두 반환 단위를 섞지 않는다. |
| 구조 유효성 | 용해로는 `structureProblem`을 직접 재검사하고 합금로는 캐시, 가마는 문 기준 탐색 | 캐시를 복제하기 전에 A의 무효화 누락부터 재현한다. 외부 장식과 포트 부착물은 본체 검사와 구분한다. |

## 3. 합치면 오히려 위험한 경로

- `ForgingToolRecipe`의 단조용 망치는 작업도구 조합이다. 양손 둔기와 대검은 이미 `ForgingPattern` → `finishStrike` → `AssemblyMenu.applyParts` → `DaggerStats.apply`를 공유한다. 무기마다 단조 전체를 따로 만든 증거는 발견하지 못했다.
- `ThermalExperiment`의 혼합은 실험 식별 문제다. `SmeltingFurnaceEntity.canStore`는 잔량과 다른 금속을 차단한다. `AlloyBatch`는 서로 다른 금속을 요구한다. 온도 환산을 공유하더라도 세 상태 전이는 각각 보존한다.
- `CrucibleHalfRecipe`는 방향 고정 반죽, `CruciblePartRecipe`는 점토를 이용한 합금용 부품이다. `AnvilMaterial`과 `BladeMaterial`도 읽는 모양은 같지만 저장 키와 대상이 다르다.
- `AlloyTrialMenu`의 실제 설비와 테스트용 메뉴는 배출 대상이 다르다. 테스트에서 인벤토리로 주조된 것을 설치형 수도꼭지 검증으로 취급하지 않는다.

## 4. 역할 기준 이름 후보 · 변경하지 않음

| 현재 | 후보 | 주의점 |
|---|---|---|
| `DaggerStyle` | `WeaponStyle` | enum 상수, 스타일 ID, 숫자 순서, 도안 경로는 별도의 호환 대상이다. |
| `DaggerModels` | `WeaponModels` | 기존 `dagger_assembled` 리소스 경로는 그대로 둔다. |
| `DaggerStats` | `WeaponStats` | 공식 버전과 기존 저장 키를 유지한다. |
| `DaggerCombat` | `WeaponCombatEvents` | 창 거리·둔기·단검 이벤트와 `SpearCombat` 참조를 확인한다. |
| `ForgedBladeItem` | `ForgedPartItem` | 가드·손잡이·폼멜도 사용한다. `BladeMaterial` 키는 별개다. |
| `BlueprintTable` | `BlueprintRegistry` | 장비 등록과 기존 무기 갱신도 있어 단순한 테이블 블록이 아니다. |
| `AlloyTrial` | `AlloyRegistry` 검토 | 명령·구조 변경 통지까지 담당한다. 역할 분리 전에는 Registry로만 설명하기 어렵다. |
| `CokeOven*` | `Kiln*` | 도가니 소성까지 담당한다. 이름 변경과 저장 ID 변경을 분리한다. |
| `ForgingScreen` | 역할 분리 후 재검토 | 화면 렌더링과 블록·아이템 색상 이벤트를 함께 담당한다. |

## 5. 확인표

아래 항목은 실행 전이다. 각 비교에 사용한 저장본과 변경 전 값을 남기면 회귀 여부를 판별할 수 있다.

- [ ] 일반·네더 가마에서 도가니 17/18, 71/72, 89/90 원목 경계, 여분 원목, 석탄 혼재, 점화 대기 만료, 빈손 회수.
- [ ] 일반·네더 용해로를 네 방향으로 세워 풀무구멍/출탕구 0·1·복수, 티어 혼합, 네더 굴뚝 네 위치와 4층 오프셋 확인.
- [ ] 빈 틀·이미 찬 틀·부족한 잔량·동시 개방·수도꼭지 제거 전후의 입력과 저장량 합계 확인. 일반과 합금 분리.
- [ ] 합금 2/9종에서 중복 거부, 첫 완료 기준 정확한 제한 틱과 다음 틱, 조기 교반, 일부 배출 후 재접속.
- [ ] 연구대 3종에서 일반 클릭·Shift 클릭·출력 보호·시료 교체·종이 부족, 일지 재접속과 동점 병합.
- [ ] 단조 하한−1/하한/상한/상한+1, 빌릿 전환 직전·직후 재가열, 도안 교체와 구형 점수 작업 재개.
- [ ] 한손·양손 도끼 머리 교차 조립, 손잡이 교체, 마모율·등급·버전 보존, 장창 저장물의 빈 두 번째 칸.
- [ ] 단창·장창 거리 R−2, R−1, R, R 초과 및 에픽파이트 연동 유무를 구분한다.
