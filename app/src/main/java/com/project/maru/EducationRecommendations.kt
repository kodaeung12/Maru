package com.project.maru

internal data class EducationActivity(
    val title: String,
    val description: String
)

internal data class EducationRecommendation(
    val key: String,
    val title: String,
    val description: String,
    val activities: List<EducationActivity>,
    val sourceLabel: String,
    val sourceUrl: String
)

internal object EducationRecommendations {
    private const val INFANT_CURRICULUM_URL =
        "https://www.moe.go.kr/boardCnts/viewRenew.do?boardID=312&boardSeq=102949&lev=0&m=0301"
    private const val NURI_PLAY_URL =
        "https://i-nuri.go.kr/teacher/board/view.do?board_idx=375&data_type=normal&manage_idx=25&menu_idx=19"
    private const val ELEMENTARY_CURRICULUM_URL =
        "https://www.moe.go.kr/boardCnts/viewRenew.do?boardID=141&boardSeq=93458&lev=0&m=0302"
    private const val PARENT_EDUCATION_URL =
        "https://central.childcare.go.kr/lcentral/d1_40000/d1_600061/d1_600222/d1_600223.jsp"

    val all = listOf(
        EducationRecommendation(
            key = "0-2",
            title = "만 0~2세와 함께하는 놀이",
            description = "아이의 관심을 따라 주변을 탐색하고, 보호자와 주고받는 놀이를 해봐요.",
            activities = listOf(
                EducationActivity("소리와 표정 주고받기", "아이의 소리나 표정을 따라 하고 잠깐 기다려 주세요. 아이가 반응하면 다시 말을 건네며 대화를 이어가요."),
                EducationActivity("안전한 물건 탐색하기", "큰 천이나 큰 블록처럼 삼킬 위험이 없는 안전한 물건을 함께 살펴보고, 만지고 움직이며 느낀 점을 말해주세요."),
                EducationActivity("그림책 함께 보기", "짧은 그림책을 보며 아이가 바라보거나 가리키는 그림의 이름을 말해주고, 아이의 반응을 기다려 주세요.")
            ),
            sourceLabel = "교육부 · 2024 개정 표준보육과정 자료",
            sourceUrl = INFANT_CURRICULUM_URL
        ),
        EducationRecommendation(
            key = "3-5",
            title = "만 3~5세와 놀이로 배워요",
            description = "누리과정은 연령별 학습량보다 놀이와 일상에서의 경험을 중요하게 다뤄요.",
            activities = listOf(
                EducationActivity("역할놀이 이어가기", "아이가 고른 역할이나 상황을 따라가며 필요한 소품과 이야기를 함께 만들어 보세요."),
                EducationActivity("산책하며 비교하기", "주변의 잎이나 돌을 안전하게 관찰하고 색, 모양, 크기에서 다른 점을 찾아봐요."),
                EducationActivity("몸짓과 그림으로 표현하기", "노래를 몸으로 표현하거나 놀이 뒤 기억에 남는 장면을 그림으로 그려 이야기를 나눠요.")
            ),
            sourceLabel = "i-누리 · 2019 개정 누리과정 놀이이해자료",
            sourceUrl = NURI_PLAY_URL
        ),
        EducationRecommendation(
            key = "6",
            title = "만 6세와 함께 해볼 활동",
            description = "정답을 가르치기보다 아이가 직접 말하고 시도해보도록 도와주세요.",
            activities = listOf(
                EducationActivity("그림책 이야기 바꾸기", "함께 읽은 이야기에서 다음 장면을 상상하고 아이가 생각한 결말을 말이나 그림으로 표현해요."),
                EducationActivity("생활 속 수 찾기", "산책이나 장보기에서 숫자를 찾아보고, 개수를 세거나 두 무리를 비교해봐요."),
                EducationActivity("하루 준비 순서 만들기", "외출 준비처럼 익숙한 일을 순서 그림이나 말로 정리하고 아이가 직접 해보게 해요.")
            ),
            sourceLabel = "교육부 · 초·중등학교 교육과정",
            sourceUrl = ELEMENTARY_CURRICULUM_URL
        ),
        EducationRecommendation(
            key = "7",
            title = "만 7세와 함께 해볼 활동",
            description = "아이가 다니는 학교와 학년에 맞춰 활동 난이도를 조절해 주세요.",
            activities = listOf(
                EducationActivity("우리 동네 관찰 지도", "집 주변에서 자주 가는 장소를 관찰해 간단한 그림 지도로 표시하고 서로 설명해요."),
                EducationActivity("장보기 역할놀이", "가게 놀이에서 물건을 고르고 수량을 세며 필요한 말을 주고받아요."),
                EducationActivity("규칙을 정해 함께 놀기", "가족이 함께 할 놀이의 규칙을 아이와 정하고, 놀이가 끝난 뒤 어떤 점이 재미있었는지 나눠요.")
            ),
            sourceLabel = "교육부 · 초·중등학교 교육과정",
            sourceUrl = ELEMENTARY_CURRICULUM_URL
        ),
        EducationRecommendation(
            key = "8",
            title = "만 8세와 함께 해볼 활동",
            description = "아이의 학교 학년과 흥미에 맞춰 읽기, 관찰, 만들기를 일상과 연결해봐요.",
            activities = listOf(
                EducationActivity("관찰 기록장 만들기", "식물이나 날씨처럼 관심 있는 것을 정해 며칠간 관찰하고 그림이나 짧은 문장으로 기록해요."),
                EducationActivity("읽고 질문 만들기", "함께 읽은 글에서 궁금한 점을 한 가지씩 골라 답을 찾아보고 서로 설명해요."),
                EducationActivity("생활 문제 해결하기", "정리 공간 만들기처럼 집에서 해결할 일을 고르고, 방법을 계획해 함께 만들어봐요.")
            ),
            sourceLabel = "교육부 · 초·중등학교 교육과정",
            sourceUrl = ELEMENTARY_CURRICULUM_URL
        ),
        EducationRecommendation(
            key = "parent",
            title = "아이의 놀이를 함께 키워요",
            description = "놀이를 이끌기보다 아이의 관심을 살피고 대화와 환경으로 지원해 주세요.",
            activities = listOf(
                EducationActivity("아이의 말을 이어주기", "아이의 말이나 행동을 주의 깊게 보고, 짧은 질문이나 반응으로 놀이를 이어가요."),
                EducationActivity("아이 스스로 해볼 시간 주기", "바로 대신 해주기보다 아이가 시도할 시간을 주고, 필요할 때 도움을 제안해요."),
                EducationActivity("함께 쉬고 돌아보기", "놀이가 끝난 뒤 좋았던 점을 이야기하고, 아이가 쉬고 싶어 하면 편안히 쉴 수 있게 해요.")
            ),
            sourceLabel = "중앙육아종합지원센터 · 온라인 부모교육",
            sourceUrl = PARENT_EDUCATION_URL
        )
    )

    fun defaultKey(age: Int): String = when {
        age <= 2 -> "0-2"
        age <= 5 -> "3-5"
        age >= 8 -> "8"
        else -> age.toString()
    }

    fun find(key: String?): EducationRecommendation =
        all.firstOrNull { it.key == key } ?: all.first { it.key == "0-2" }
}
