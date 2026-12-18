# Blacksmith 역기획서 · NeoForge 1.21.1

2026-12-17 | `port/neoforge-1.21.1` | `64355f5194ba3292038ffe54d75452bc79dab0a9` **이후 로컬 작업본**  
대상은 이 저장소의 `src/main`이다. Forge판이나 과거 기획을 근거로 빈칸을 채우지 않았다. 아래 동작은 소스에서 확인한 경로이며 실제 플레이 검증과 구분한다.

## 1. 다음 작업자가 먼저 확인할 것

1. 저장소 루트에서 `git status -sb`, `git rev-parse HEAD`, `git diff --stat`을 확인한다. 당시 원격은 `neoforge/main`이다. 현재 문서의 기준은 커밋만 체크아웃한 상태와 다르다.
2. 당시 미커밋 변경은 `BlacksmithMod`, `Config` 삭제, `ForgingAnvilEntity`, 연구대 메뉴 4종, `ResearchData`, `SmeltingFurnaceBlock`과 신규 `research/MaterialTestMenu.java`다. 신규 파일은 당시 미추적이라 일반 `git diff`에 안 나온다. 이 파일이 없으면 세 연구대의 부모 클래스가 없다.
3. [독립 구현 대조표](Blacksmith-Logic-Audit.md)에서 작업 영역의 차이와 확인 절차를 읽는다. 특히 단조 도안의 칸 수와 스탯 계수는 다른 값이다. 현재 수치를 보존한 채 원인을 확인한다.
4. Java 경로의 기준은 `src/main/java/io/github/leejihoon1592/blacksmith/`, 리소스는 `src/main/resources/`다. 아래 이름은 검색할 실제 클래스·메서드다. 기존 [단조 설계 문서](Blacksmith-Forging-Design.md)는 배경 자료다.

### 현재 플레이 흐름

가마에서 연료와 도가니를 만든다. 용해로에서 원료를 녹여 틀에 붓는다. 합금은 별도 합금로에서 서로 다른 주괴의 용융 시점과 교반을 관리한다. 단조화덕으로 가열한 재료를 모루에서 도안대로 가공하고 조립대에서 무기를 완성한다. 연구는 재료의 물성을 알아내 기록하는 별도 경로다. 이 순서 전체를 강제하는 퀘스트 조건으로 해석하지 않는다.

| 기능 | 현재 구현 경계 |
|---|---|
| 일반·네더 용해로 | 구조 판정은 다르고 용해 엔티티와 메뉴는 같다. 화면에 등록된 설비 슬롯은 원료 1칸이다. 엔티티에는 별도 연료 필드가 남아 있다. 저장량은 810 mB다. 9개·81개 일괄 입력은 현 동작에 없다. |
| 혼합 | 연구 실험의 혼합 판정, 용해로의 다른 금속 저장 차단, 합금로의 계획된 배합은 별개다. |
| 출탕 | 바로 아래 설치된 빈 주괴틀·블록틀에 맞는 양이 있어야 한다. 바닥에 슬래그를 흘리는 경로는 이 처리에 없다. |
| 단조 | 무기용 머리·날·부속 제작은 공통 모루 경로다. 작업용 망치와 집게는 `ForgingToolRecipe`에서 만든다. |
| 연구 기록 | 재료 일지와 플레이어 영구 데이터가 함께 관여한다. 시료의 실제 물성과 유저가 추정한 값을 구분한다. |

## 2. 등록과 데이터

`BlacksmithMod` 생성자가 공용 BLOCKS, ITEMS, CREATIVE_MODE_TABS에 기능별 등록을 연결한다. `MetalIngots` → 가마·건축 → `ResearchRegistry` → `BlueprintTable` → `SmeltingBlocks` → `AlloyTrial` 순서를 참고한다. `@EventBusSubscriber`로 직접 구독하는 클래스도 있어 호출부 검색만으로 삭제 여부를 판단할 수 없다. 예제 블록과 음식의 ID는 남아 있다.

- `material/MetalIngots`의 20개 금속은 내구·연마·강도·탄성·전도 5개 수치를 가진다. `MetalForms.register`가 금속마다 원료, 너깃, 채광 조각, 금속 블록, 원료 블록, 광석 4종을 등록한다. 등록 여부만으로 월드 생성 빈도를 판단할 수 없다.
- `data/blacksmith/research/thermal.json`의 특화 20종과 모암 4종은 `ResearchData.reload` 경로로 읽는다. `byproducts`와 `sample_byproducts`는 모두 비어 있다. 모암은 stone, deepslate, netherrack, end_stone이다.
- `research/thermal/MaterialPhysics`에서 녹는점은 1000 + 내구×38 + 강도×38 + 탄성×25 + 연마×15 − 전도×20을 10도 단위로 올림한다. 용융 시간(초)은 특화 기본 시간 + 내구×2 + 강도×3 + 탄성×2 − 연마×2 − 전도×2다. 단조 하한과 상한은 녹는점의 70%, 90%를 각각 10도 단위로 올린다. 무게는 `weight`의 구간식, 난이도는 다섯 수치와 무게의 합을 5로 나눠 올림한다.
- `data/blacksmith/recipe` 342개, `loot_table` 331개, `capabilities` 11개, `forging_patterns` 324개는 파일 수다. 모두 게임 내에서 획득 가능하다는 뜻은 아니다.

## 3. 가마와 용해로

### 가마 · coke 패키지

`CokeOvenStructure.atDoor`는 문의 상·하단을 검사하고 수평 네 방향에서 바닥 중심을 찾는다. 높이는 5~8이다. 바닥·벽은 5×5에서 네 모서리를 검사하지 않고, 내부는 3×3이다. 지붕은 중앙 굴뚝과 주변 벽돌 8개를 검사한다. 일반·네더 문이 벽돌과 굴뚝 종류를 정한다. 문·더미·굴뚝의 동작은 각각 `CokeOvenDoorBlock`, `CokeOvenPileBlock`, `CokeOvenChimneyEntity`에 있다.

| 과정 | 코드에서 확인한 규칙 |
|---|---|
| 도가니 반죽 | `recipe/smelting_crucible.json`은 일반 반죽 7개를 U자 배치해 반죽 1개를 만든다. 네더는 좌우 각 5개의 방향 고정 도안과 좌우 합치기다. `CrucibleHalfRecipe`가 거울상 자동 매칭을 막는다. 합금용 `alloy/CruciblePartRecipe`는 별도다. |
| 점화 | `CokeOvenFiring.ignite`에서 반죽과 다른 처리물 혼재·파손을 거른다. 도가니는 점유 칸당 원목 18개다. 일반 18, 네더 72, 함께 90이다. 석탄 경로는 원목 최소 18개, 석탄 최소 2개다. |
| 대기·가동 | 점화 후 WAITING 만료는 200틱. `startProcessing`이 FIRING으로 전이하고 문 완료 틱과 굴뚝을 시작한다. 20 TPS에서 도가니 90초, 일반 코크스 10분, 네더 코크스 8분이다. |
| 완료 | `finish`가 원목을 전량 소모한다. 도가니는 구운 블록으로 교체하며 `OvenCrucibleBlock.pickUp`이 빈손 회수를 처리한다. 코크스는 열별 나머지를 이월해 전체 석탄량×2/3을 내림한다. |
| 관찰 | `smokeAt`은 진행률 30%까지 흰색, 70%까지 검정, 90%까지 회색, 이후 약한 흰색을 낸다. 종료 직후와 초반에 모두 흰색이 가능하다. |

### 용해로 · smelting 패키지

기준 좌표는 정면에서 본 2층 본체다. `SmeltingFurnaceBlock.structureProblem`이 일반과 네더로 분기한다. 본체 바로 아래 화로는 본체와 방향이 같아야 한다.

| 층 | 일반 | 네더 |
|---|---|---|
| 1층 | 3×3 정면 가운데 화로 | 4×4 정면 왼쪽에서 두 번째 화로 |
| 2층 | 화로 위 본체, 중앙 일반 도가니 | 화로 위 본체, 중앙 2×2 네더 도가니의 완전성 확인 |
| 3층 | 중앙 굴뚝 | 중앙 2×2 중 굴뚝 정확히 하나, 나머지 세 칸은 벽체 후보 |
| 4층 | 굴뚝 바로 위 굴뚝 | 선택한 굴뚝 바로 위 굴뚝 |

벽체 후보는 해당 티어의 내화벽돌·풀무구멍·출탕구다. 구조 전체에서 구멍과 출탕구가 각각 하나 이상 필요하고 여러 개도 허용한다. 외부 풀무와 수도꼭지는 구조 판정에 포함되지 않는다. `portOwner`는 주변 후보를 찾아 두 노가 한 포트를 공유하면 소유자를 돌려주지 않는다. 조립에 성공해도 외부에서 접근 가능한지는 별도다.

`SmeltingFurnaceEntity.tick`은 아래 화로 연료를 우선 사용하고 조건에 따라 내부 연료 슬롯을 쓴다. `SmeltingFuel`의 기본/풀무 상한은 일반 900/2000°C, 코크스 1400/2500°C다. 상승은 틱당 최대 10도, 목표 초과 시 5틱마다 1도 하강한다. `material`이 식별되고 저장 가능하며 녹는점 이상일 때 진행된다. 온도만 낮아지면 진행이 멈춘다. 완료 시 원료를 비우고 저장량을 늘린다. `canStore`는 잔량이 있으면 같은 금속만 허용한다.

### 출탕과 냉각

`BrickSpoutBlock` → `FaucetBlock.canSurvive/tick` → `SmeltingFurnaceBlock.forOutlet` → `SmeltingFurnaceEntity.pour` 순이다. 일반 경로에서 소유자를 찾지 못할 때 합금로를 확인한다. 가까이에만 둔 수도꼭지는 작동하지 않는다. 열려 있고 배출하지 못하면 10틱 뒤 재시도한다.

`MetalVolume`의 내부 1단위는 0.5 mB다. 티끌 5, 조각 20, 주괴 180, 블록 1620단위다. `PlacedMouldBlock.capacity`는 주괴 또는 블록 용량을 반환한다. `pour(capacity, false)`는 부족한 양을 일부만 빼지 않는다. `PlacedMouldEntity.COOLING_TICKS`는 200틱이다. `SolidifiedMetalItem`의 양수이면서 주괴 미만인 잔량은 재용해 입력으로 인정된다.

## 4. 합금로 · alloy 패키지

- `AlloyFurnaceBlock.structureProblem`은 4×4×3 구조, 벽돌, 정해진 화로·풀무구멍 위치, 내부 2×2×2 도가니를 검사한다. 출탕구 자리에는 방향이 맞는 출탕구 외에 일반 벽돌도 통과 가능한 분기가 있다. 실제 배출에는 출탕구와 수도꼭지가 필요하다.
- `AlloyFurnaceEntity.structureProblem`은 경계 청크와 캐시를 관리한다. `mixin/LevelChunkMixin` → `AlloyTrial.onStructureBlockChanged` → `structurePartChanged`가 블록 교체를 통지한다.
- `AlloyTrialMenu`는 실제 노와 테스트 경로를 같이 처리한다. 실제 노는 설치한 틀, 테스트 경로는 인벤토리의 틀을 사용한다. `TEST_TEMPERATURE`를 실제 노 온도로 간주하지 않는다.
- `AlloyBatch.addIngot`은 목표 2~9종, 중복 금속 금지, 메뉴 칸당 1개다. `tick`은 각 금속이 녹는점 이상인 틱을 누적한다. 첫 금속이 모두 녹으면 제한 시간이 시작된다. 제한 틱을 **초과**하면 TIMED_OUT, 준비 전에 저으면 EARLY_STIR, 준비 후 저으면 SUCCEEDED다.

| 금속 수 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 |
|---|---|---|---|---|---|---|---|---|
| 제한 초 | 10 | 9 | 8 | 7 | 5 | 4 | 3 | 2 |
| 보너스 % | 10 | 20 | 35 | 45 | 60 | 70 | 80 | 100 |

`AlloyFormula.combine`은 물성별로 0을 제외한 평균을 반올림하고 그 물성에 기여한 금속 수로 보너스를 적용한다. 무게·녹는점·단조 범위·색은 기본 물성, 난이도는 보정 물성과 무게를 쓴다. `AlloyTrialMenu.castingData`가 결과를 기록한다. 성공한 배치의 남은 주괴 수는 목표 수−배출 수다. `AlloyFurnaceEntity.pour`는 전량 배출 뒤에 입력과 배치를 초기화한다. 실패 초기화는 `RESET` 경로를 확인한다.

## 5. 연구와 기록

`ResearchRegistry`가 등록한 5개 설비는 `ResearchBlockEntity.createMenu`에서 분기한다. 연구 메뉴의 숫자 인덱스에는 **저장 칸 번호와 화면에 슬롯을 추가한 순서**가 따로 있다.

| 설비 | 입력과 판정 | 추적할 코드 |
|---|---|---|
| 열 연구 | 원료는 금속 단일 성분, 채광 조각은 금속 4와 모암 8에 설정된 추가 성분이 있으면 1을 더한다. 실험 구성값이다. | `ResearchData.sample`, `RawFragmentItem.researchHost` |
| 연구대·일지 | 모드 0은 열 실험, 1은 일지와 관찰지, 2는 손에 든 일지 열람이다. | `research/thermal/ResearchMenu`, `ResearchNetwork` |
| 강도 | 0.5 단위 후보 10개, 4회차. 시료 변경 시 흠집 관찰과 시작 후보를 갱신한다. | `strength/StrengthCandidates`, `ScratchResult`, `StrengthResearchMenu` |
| 탄성 | 시료별 최대 3회. 시작과 낙하 시점을 구분한다. | `elasticity/ElasticityResearchMenu`, `ElasticityTiming`, `ElasticityMeasurement` |
| 연마 | 힘 0~30, 최대 4회. 시작·적용 시점을 구분한다. | `polish/PolishResearchMenu`, `PolishingForce`, `PolishingTiming`, `PolishingDepth` |

열 연구는 `ResearchBlockEntity.tickServer`에서 풀무 입력과 연료를 계산한다. 온도 범위는 0~2200°C다. `ThermalExperiment.tick`은 성분마다 최초 도달과 완료를 따로 기록한다. 시작 후 미완료인 성분이 동시에 둘 이상이면 혼합 표시가 남는다. 온도가 내려가도 경과 시간은 흐르며 유효 가열 시간만 멈춘다. 관찰 순간 `ResearchSupplies.consumePaper`가 실패하면 해당 관찰은 재발행되지 않는다. 실험 ID, 진행도, 혼합 상태, 대기 결과를 저장하는 코드는 `ResearchBlockEntity`에서 찾는다.

`ResearchNetwork.register`는 서버의 현재 메뉴와 컨테이너 ID를 확인한 뒤 `ResearchMenu.record`에 넘긴다. `ResearchData.record`에서 오차가 0.0001 미만이면 등급 2, 허용 범위 안이면 1, 밖이면 0이다. `syncJournal`은 일지의 `ResearchEntries`를 플레이어 영구 영역 `BlacksmithResearchEntries`와 속성별로 병합한다. 더 높은 등급만 기존 값을 교체하며 동점에서는 플레이어 쪽 값이 남는다. 저장 결과를 일지에 다시 복사한다.

로컬의 `MaterialTestMenu`는 시료 7, 종이 8, 펜 9, 출력 1부터를 사용한다. 강도는 출력을 먼저 추가한 뒤 종이·펜·시료, 탄성·연마는 시료·종이·펜 뒤 출력이다. Shift 클릭의 목적지는 입력 세 칸으로 제한한다. 열 연구의 입력 번호와 동작은 별도다.

## 6. 도안에서 단조까지

1. **도안 작성** — `BlueprintNetwork` → `BlueprintMenu.draft`가 현재 작업대·종이·펜·경로·모델 존재를 확인한다. 결과를 기존 더미 또는 빈칸에 넣은 뒤 종이 1장만 뺀다. 공간이 없으면 소모하지 않는다. `Model`은 `blacksmith:blueprints/<분류>/<부품>/<변형>` 형태다.
2. **도안 읽기** — `ForgingAnvilBlock.nearbyBlueprint`와 `ForgingPattern.forBlueprint`를 거친다. 커스텀은 `CustomBlueprints.template` 경로를 쓰고 옛 도끼 이름은 `DaggerStyle.numberedAxeBlueprint`에서 정규화한다. `load`는 모드 파일에서 직접 읽어 성공·실패 모두 캐시한다. 리소스 재로드만으로 캐시 갱신을 가정하지 않는다.
3. **가열** — `ForgeHearthMenu`의 작업 5×5칸은 칸당 1개, 연료는 별도다. `ForgeHearthEntity.heatWork`는 10틱마다 최대 50°C씩 가열하고 노 온도와 녹는점−1 중 낮은 값에서 멈춘다. `ForgeHeat.temperature`는 저장 온도와 게임 시각 차이로 초당 10°C씩 20°C까지 냉각한다.
4. **배치** — `ForgingGrid`의 25칸과 패턴 JSON의 5행 5열을 대응시킨다. `#`는 재료, `.`은 빈칸이다. 위치는 정규화한다. 창·둔기와 일부 검 부품은 좌우 반전, 도끼 머리는 별도 방향 집합을 사용한다. `ForgingPattern.status`는 모든 재료가 각자 허용 범위 안에 있어야 READY를 준다. 경계값은 포함한다.
5. **타격** — `ForgingAnvilBlock.startStrike` → `ForgingStrikeMenu.clickMenuButton` → `ForgingQuality.judge` → `ForgingAnvilBlock.finishStrike`. 서버는 재입력·유효 거리와 상태·시간을 확인한다. 음수 또는 서버 경과보다 100ms 넘게 앞선 값은 거절한다. 완료 전에 동일 도안과 현재 온도·배치를 다시 검사한다.
6. **중간재** — 여러 칸 도안에서 `hits × 5 ≥ total`이며 미완료이면 주괴들을 빌릿으로 합친다. 최저 온도와 정규화된 모양을 저장한다. 재개 시 같은 도안, 맞는 모양, 다른 재료가 없는지 확인한다. `ForgingAnvilEntity.progress`는 작업 UUID와 Member 중복, 개수, 저장 진행 일치를 확인한다.
7. **완성** — `ForgingMaterial.collect`는 모든 재료 태그가 같으면 그대로 쓰고 다르면 물성별 평균을 내어 무게·난이도·온도·색을 다시 계산한다. `finishStrike`가 스타일, 커스텀 도안, 재질, 등급과 점수를 기록한다. 일부 대검·창 부품은 모루 위 결과 위치도 조정한다.

| 난이도 | 1~4 | 5~8 | 9~11 | 12 이상 |
|---|---|---|---|---|
| 타격 수 | 5 | 7 | 9 | 11 |

판정 거리는 1, 4, 9, 17 이하와 그 밖에서 FANTASTIC, PERFECT, GOOD, BAD, MISS로 나뉜다. 해당 순서의 점수는 현행 30/25/20/15/10, 구형 20/15/10/5/−2다. 등급표는 타격 수와 경계가 다르다. 난이도 7 이하, 8~10, 11 이상으로 `CUTS`를 선택하고 기존 작업은 `LEGACY_CUTS`도 확인한다. 등급 0~10의 보정률은 80, 100, 105, 110, 115, 120, 125, 130, 140, 150, 160%다.

## 7. 조립·분해·전투

`AssemblyFamily`는 검류, 단창, 장창, 한손·양손 둔기, 한손·양손 도끼의 일곱 조립 계열을 정의한다. 검류 안에서 날에 따라 실제 결과가 갈린다. `AssemblyMenu`의 저장 칸은 0 날/머리, 1 가드 또는 두 번째 자루, 2 손잡이, 3 폼멜이다. 단창과 한손 둔기·도끼는 1번 칸을 숨긴다. 장창은 기존 저장물에서 1번이 비어 있는 경우도 허용한다.

- `applyParts`가 `DataComponents.CONTAINER`에 부품을 넣고 비어 있지 않은 부품 등급의 산술평균에서 소수부를 버린다. `DaggerStats.apply`가 능력치를 생성하고 가장 큰 회수 마모율을 반영한다. `storedParts`와 `clicked`에서 분해 및 부품 교환 조건을 살핀다. 교환 시 기존 마법부여 레벨을 1 낮추는 경로가 있다.
- 부품별 공격력 증가량은 계산용 수량 × (연마×0.06 + 강도×0.04)다. 총무게는 계산용 수량 × 재료 Weight × 0.1의 합이다. 공속은 기본값 − (총무게 − 계산용 총량×1.2)×0.07을 0.3~2.8로 제한한다. 등급은 공격력·최대 내구·치명타 배율에 적용된다. 치명타 확률은 최종 0~1로 제한한다.
- `DaggerStats.formula`와 `axeFormula`의 기본값은 아래와 같다. 치명타 확률은 보정 전 값이며 최종 표시값과 다르다.

| 무기 | 기본 공격 | 기본 공속 | 기본 치명 확률 | 기본 배율 |
|---|---:|---:|---:|---:|
| 단검 | 2 | 2.3 | 45% | 1.5 |
| 숏소드 | 3 | 2 | 30% | 1.5 |
| 롱소드 | 3 | 1.6 | 15% | 1.5 |
| 대검 | 10 | 1.23 | 5% | 2 |
| 특대검 | 12 | 0.9 | 5% 고정 | 2.5 |
| 단창 | 5 | 1.35 | −4% | 1.5 |
| 장창 | 10 | 1 | −5% | 1.5 |
| 한손 둔기 | 7 | 1.35 | 10% | 1.5 |
| 양손 둔기 | 12 | 1 | −10% | 1.5 |
| 한손 도끼 | 8 | 1.23 | 15% | 1.5 |
| 양손 도끼 | 12 | 0.75 | −10% | 1.5 |

`DaggerCombat`은 전투 이벤트 전반을 처리한다. `DaggerStyle.spearReach`의 단창/장창 기본 사거리는 3/5다. `applySpearDistance`는 유효 거리 R 밖을 취소하고 R−2 이하는 50%, R−1 이하는 80%, 남은 구간은 단창 150%·장창 200%다. 에픽파이트 창 휩쓸기는 거리 초과 판정 후 배율 적용에서 빠진다. `SpearCombat`의 충돌체와 `DaggerCombat.spearReach` 양쪽을 확인한다. `EpicFightCombat`, `MaceCombat`, `HeavyMaceCombat`, `HeavyMaceChargeSkill`, `AxeCombat`은 별도 연동 경로다.

## 8. 저장 호환과 확인 방법

| 대상 | 읽기·쓰기 기준 |
|---|---|
| 원료와 합금 | `AnvilAssemblyRecipe.material`, `AlloyTrialMenu.castingData`, `AlloyCasting.ingotData`. 합금은 `Alloy` 하위 태그다. |
| 주조 | 이동 중 `CastMetal`, `CastVolume`과 설치 엔티티의 `Volume`을 구분한다. `MetalVolume.fromLegacyIngots/fromWholeMillibuckets`도 확인한다. |
| 단조 | `AnvilMaterial`, `BladeMaterial`, `ForgingProgress`, `ForgeHeat`, `ForgeHeatedAt`, `ForgingGrade`는 서로 다른 객체의 데이터다. |
| 완성 무기 | `WeaponFormulaVersion`, `WeaponWeight`, `CriticalChance`, `CriticalMultiplier`, `DamageBonus` 및 부품 컨테이너. `BlueprintTable`의 서버 측 갱신이 `DaggerStats.updateLegacyStats`를 호출한다. |

Java 21, Minecraft 1.21.1, NeoForge 21.1.267, mod ID `blacksmith`. `build.gradle`의 에픽파이트 컴파일 의존성은 `run/mods/epic-fight-*-mc1.21.1-neoforge.jar`다. 실행 시 등록은 모드 존재 여부로 분기한다. 저장소 루트 PowerShell에서 재현할 명령은 다음과 같다.

```powershell
git status -sb
git diff --check
Get-ChildItem run/mods -Filter 'epic-fight-*-mc1.21.1-neoforge.jar'
.\gradlew.bat --version
.\gradlew.bat compileJava testClasses
.\gradlew.bat runClient
```

`src/test/java/io/github/leejihoon1592/blacksmith/research/thermal/ThermalResearchTest.java`는 main 진입점이다. IDE에서 main을 직접 실행해 분리·혼합·냉각·재개·공식을 확인한다. 테스트 클래스 컴파일은 main 실행을 보장하지 않는다. 이번 조사에서는 소스와 리소스만 읽었다. 직전 직접 컴파일은 종료 코드 0과 JAR 종료 시 접근 예외가 함께 있었고 기존 열 연구 main만 통과했다. 정식 빌드와 인게임 검증은 별도다.

## 9. 소스 탐색 색인

아래는 조사 시점의 main Java 파일 전부다. 클래스 이름을 누르면 해당 소스가 열린다. 같은 패키지 안에서도 메뉴는 입력 판정, 화면은 표시, 엔티티는 월드 상태를 먼저 살핀다.

### root (9)

[AxeCombat](../src/main/java/io/github/leejihoon1592/blacksmith/AxeCombat.java) · [BlacksmithMod](../src/main/java/io/github/leejihoon1592/blacksmith/BlacksmithMod.java) · [EpicFightCombat](../src/main/java/io/github/leejihoon1592/blacksmith/EpicFightCombat.java) · [HeavyMaceChargeSkill](../src/main/java/io/github/leejihoon1592/blacksmith/HeavyMaceChargeSkill.java) · [HeavyMaceCombat](../src/main/java/io/github/leejihoon1592/blacksmith/HeavyMaceCombat.java) · [MaceCombat](../src/main/java/io/github/leejihoon1592/blacksmith/MaceCombat.java) · [SpearCombat](../src/main/java/io/github/leejihoon1592/blacksmith/SpearCombat.java) · [ThrustTestItem](../src/main/java/io/github/leejihoon1592/blacksmith/ThrustTestItem.java) · [WorkstationMenus](../src/main/java/io/github/leejihoon1592/blacksmith/WorkstationMenus.java)

### alloy (10)

[AlloyBatch](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/AlloyBatch.java) · [AlloyBlockRecipe](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/AlloyBlockRecipe.java) · [AlloyFormula](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/AlloyFormula.java) · [AlloyFurnaceBlock](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/AlloyFurnaceBlock.java) · [AlloyFurnaceEntity](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/AlloyFurnaceEntity.java) · [AlloyTrial](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/AlloyTrial.java) · [AlloyTrialMenu](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/AlloyTrialMenu.java) · [AlloyTrialScreen](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/AlloyTrialScreen.java) · [CrucibleBlock](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/CrucibleBlock.java) · [CruciblePartRecipe](../src/main/java/io/github/leejihoon1592/blacksmith/alloy/CruciblePartRecipe.java)

### blueprint (31)

[AnvilAssemblyRecipe](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/AnvilAssemblyRecipe.java) · [AssemblyFamily](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/AssemblyFamily.java) · [AssemblyMenu](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/AssemblyMenu.java) · [AssemblyScreen](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/AssemblyScreen.java) · [BlueprintBoardBlock](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/BlueprintBoardBlock.java) · [BlueprintBoardEntity](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/BlueprintBoardEntity.java) · [BlueprintMenu](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/BlueprintMenu.java) · [BlueprintModels](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/BlueprintModels.java) · [BlueprintNetwork](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/BlueprintNetwork.java) · [BlueprintScreen](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/BlueprintScreen.java) · [BlueprintTable](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/BlueprintTable.java) · [BlueprintTableEntity](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/BlueprintTableEntity.java) · [CustomBlueprints](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/CustomBlueprints.java) · [DaggerCombat](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/DaggerCombat.java) · [DaggerModels](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/DaggerModels.java) · [DaggerStats](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/DaggerStats.java) · [DaggerStyle](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/DaggerStyle.java) · [ForgingAnvilBlock](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingAnvilBlock.java) · [ForgingAnvilEntity](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingAnvilEntity.java) · [ForgingAnvilRenderer](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingAnvilRenderer.java) · [ForgingHud](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingHud.java) · [ForgingMaterial](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingMaterial.java) · [ForgingMenu](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingMenu.java) · [ForgingPattern](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingPattern.java) · [ForgingQuality](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingQuality.java) · [ForgingScreen](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingScreen.java) · [ForgingStrikeMenu](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingStrikeMenu.java) · [ForgingStrikeScreen](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingStrikeScreen.java) · [ForgingTongsRenderer](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingTongsRenderer.java) · [ForgingToolRecipe](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/ForgingToolRecipe.java) · [PartBlueprintItem](../src/main/java/io/github/leejihoon1592/blacksmith/blueprint/PartBlueprintItem.java)

### building (6)

[BuildingChimneyBlock](../src/main/java/io/github/leejihoon1592/blacksmith/building/BuildingChimneyBlock.java) · [BuildingChimneyEntity](../src/main/java/io/github/leejihoon1592/blacksmith/building/BuildingChimneyEntity.java) · [BuildingChimneyRenderer](../src/main/java/io/github/leejihoon1592/blacksmith/building/BuildingChimneyRenderer.java) · [BuildingChimneySmokeParticle](../src/main/java/io/github/leejihoon1592/blacksmith/building/BuildingChimneySmokeParticle.java) · [CornerWoodBlock](../src/main/java/io/github/leejihoon1592/blacksmith/building/CornerWoodBlock.java) · [WoodBuildingBlocks](../src/main/java/io/github/leejihoon1592/blacksmith/building/WoodBuildingBlocks.java)

### coke (9)

[CokeOvenBlocks](../src/main/java/io/github/leejihoon1592/blacksmith/coke/CokeOvenBlocks.java) · [CokeOvenChimneyBlock](../src/main/java/io/github/leejihoon1592/blacksmith/coke/CokeOvenChimneyBlock.java) · [CokeOvenChimneyEntity](../src/main/java/io/github/leejihoon1592/blacksmith/coke/CokeOvenChimneyEntity.java) · [CokeOvenDoorBlock](../src/main/java/io/github/leejihoon1592/blacksmith/coke/CokeOvenDoorBlock.java) · [CokeOvenFiring](../src/main/java/io/github/leejihoon1592/blacksmith/coke/CokeOvenFiring.java) · [CokeOvenPileBlock](../src/main/java/io/github/leejihoon1592/blacksmith/coke/CokeOvenPileBlock.java) · [CokeOvenSmokeParticle](../src/main/java/io/github/leejihoon1592/blacksmith/coke/CokeOvenSmokeParticle.java) · [CokeOvenStructure](../src/main/java/io/github/leejihoon1592/blacksmith/coke/CokeOvenStructure.java) · [OvenCrucibleBlock](../src/main/java/io/github/leejihoon1592/blacksmith/coke/OvenCrucibleBlock.java)

### guide (2)

[GuideNetwork](../src/main/java/io/github/leejihoon1592/blacksmith/guide/GuideNetwork.java) · [MiningGuideScreen](../src/main/java/io/github/leejihoon1592/blacksmith/guide/MiningGuideScreen.java)

### item (7)

[ForgedBladeItem](../src/main/java/io/github/leejihoon1592/blacksmith/item/ForgedBladeItem.java) · [ForgingTongsItem](../src/main/java/io/github/leejihoon1592/blacksmith/item/ForgingTongsItem.java) · [GuidebookItem](../src/main/java/io/github/leejihoon1592/blacksmith/item/GuidebookItem.java) · [MaterialTooltips](../src/main/java/io/github/leejihoon1592/blacksmith/item/MaterialTooltips.java) · [MetalIngotItem](../src/main/java/io/github/leejihoon1592/blacksmith/item/MetalIngotItem.java) · [ObservationItem](../src/main/java/io/github/leejihoon1592/blacksmith/item/ObservationItem.java) · [RawFragmentItem](../src/main/java/io/github/leejihoon1592/blacksmith/item/RawFragmentItem.java)

### material (3)

[MetalForms](../src/main/java/io/github/leejihoon1592/blacksmith/material/MetalForms.java) · [MetalIngots](../src/main/java/io/github/leejihoon1592/blacksmith/material/MetalIngots.java) · [MiningToolPredicate](../src/main/java/io/github/leejihoon1592/blacksmith/material/MiningToolPredicate.java)

### mixin (1)

[LevelChunkMixin](../src/main/java/io/github/leejihoon1592/blacksmith/mixin/LevelChunkMixin.java)

### research (7)

[MaterialTestMenu](../src/main/java/io/github/leejihoon1592/blacksmith/research/MaterialTestMenu.java) · [ObservationScreen](../src/main/java/io/github/leejihoon1592/blacksmith/research/ObservationScreen.java) · [ResearchBlock](../src/main/java/io/github/leejihoon1592/blacksmith/research/ResearchBlock.java) · [ResearchBlockEntity](../src/main/java/io/github/leejihoon1592/blacksmith/research/ResearchBlockEntity.java) · [ResearchRegistry](../src/main/java/io/github/leejihoon1592/blacksmith/research/ResearchRegistry.java) · [ResearchStationScreen](../src/main/java/io/github/leejihoon1592/blacksmith/research/ResearchStationScreen.java) · [ResearchSupplies](../src/main/java/io/github/leejihoon1592/blacksmith/research/ResearchSupplies.java)

### research/elasticity (5)

[ElasticityMeasurement](../src/main/java/io/github/leejihoon1592/blacksmith/research/elasticity/ElasticityMeasurement.java) · [ElasticityResearchMenu](../src/main/java/io/github/leejihoon1592/blacksmith/research/elasticity/ElasticityResearchMenu.java) · [ElasticityResearchScreen](../src/main/java/io/github/leejihoon1592/blacksmith/research/elasticity/ElasticityResearchScreen.java) · [ElasticityTiming](../src/main/java/io/github/leejihoon1592/blacksmith/research/elasticity/ElasticityTiming.java) · [ElasticityTrajectory](../src/main/java/io/github/leejihoon1592/blacksmith/research/elasticity/ElasticityTrajectory.java)

### research/polish (5)

[PolishingDepth](../src/main/java/io/github/leejihoon1592/blacksmith/research/polish/PolishingDepth.java) · [PolishingForce](../src/main/java/io/github/leejihoon1592/blacksmith/research/polish/PolishingForce.java) · [PolishingTiming](../src/main/java/io/github/leejihoon1592/blacksmith/research/polish/PolishingTiming.java) · [PolishResearchMenu](../src/main/java/io/github/leejihoon1592/blacksmith/research/polish/PolishResearchMenu.java) · [PolishResearchScreen](../src/main/java/io/github/leejihoon1592/blacksmith/research/polish/PolishResearchScreen.java)

### research/strength (4)

[ScratchResult](../src/main/java/io/github/leejihoon1592/blacksmith/research/strength/ScratchResult.java) · [StrengthCandidates](../src/main/java/io/github/leejihoon1592/blacksmith/research/strength/StrengthCandidates.java) · [StrengthResearchMenu](../src/main/java/io/github/leejihoon1592/blacksmith/research/strength/StrengthResearchMenu.java) · [StrengthResearchScreen](../src/main/java/io/github/leejihoon1592/blacksmith/research/strength/StrengthResearchScreen.java)

### research/thermal (7)

[MaterialPhysics](../src/main/java/io/github/leejihoon1592/blacksmith/research/thermal/MaterialPhysics.java) · [ResearchCommands](../src/main/java/io/github/leejihoon1592/blacksmith/research/thermal/ResearchCommands.java) · [ResearchData](../src/main/java/io/github/leejihoon1592/blacksmith/research/thermal/ResearchData.java) · [ResearchMenu](../src/main/java/io/github/leejihoon1592/blacksmith/research/thermal/ResearchMenu.java) · [ResearchNetwork](../src/main/java/io/github/leejihoon1592/blacksmith/research/thermal/ResearchNetwork.java) · [ResearchScreen](../src/main/java/io/github/leejihoon1592/blacksmith/research/thermal/ResearchScreen.java) · [ThermalExperiment](../src/main/java/io/github/leejihoon1592/blacksmith/research/thermal/ThermalExperiment.java)

### smelting (35)

[AlloyCasting](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/AlloyCasting.java) · [BellowsBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/BellowsBlock.java) · [BellowsClient](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/BellowsClient.java) · [BellowsInletBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/BellowsInletBlock.java) · [BellowsUse](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/BellowsUse.java) · [BrickSpoutBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/BrickSpoutBlock.java) · [CastMouldItem](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/CastMouldItem.java) · [CrucibleHalfRecipe](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/CrucibleHalfRecipe.java) · [FaucetBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/FaucetBlock.java) · [FireboxBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/FireboxBlock.java) · [FireboxEntity](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/FireboxEntity.java) · [FireboxMenu](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/FireboxMenu.java) · [FireboxScreen](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/FireboxScreen.java) · [ForgeHearthBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/ForgeHearthBlock.java) · [ForgeHearthEntity](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/ForgeHearthEntity.java) · [ForgeHearthMenu](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/ForgeHearthMenu.java) · [ForgeHearthRenderer](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/ForgeHearthRenderer.java) · [ForgeHearthScreen](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/ForgeHearthScreen.java) · [ForgeHeat](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/ForgeHeat.java) · [ForgeHeatRenderType](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/ForgeHeatRenderType.java) · [ForgingGrid](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/ForgingGrid.java) · [MetalPalette](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/MetalPalette.java) · [MetalVolume](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/MetalVolume.java) · [MouldContentsRenderer](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/MouldContentsRenderer.java) · [PlacedMouldBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/PlacedMouldBlock.java) · [PlacedMouldEntity](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/PlacedMouldEntity.java) · [SmeltingBlocks](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/SmeltingBlocks.java) · [SmeltingCrucibleBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/SmeltingCrucibleBlock.java) · [SmeltingFuel](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/SmeltingFuel.java) · [SmeltingFurnaceBlock](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/SmeltingFurnaceBlock.java) · [SmeltingFurnaceEntity](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/SmeltingFurnaceEntity.java) · [SmeltingScreen](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/SmeltingScreen.java) · [SmeltingScreenMenu](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/SmeltingScreenMenu.java) · [SolidifiedMetalItem](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/SolidifiedMetalItem.java) · [UnmouldRecipe](../src/main/java/io/github/leejihoon1592/blacksmith/smelting/UnmouldRecipe.java)
