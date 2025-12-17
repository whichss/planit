package com.example.planit.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AiPrompts {

    /**
     * AI 매직 인풋 프롬프트 (스마트 세분화 포함) - 기본 버전
     */
    public static String getMagicInputPrompt(String userInput) {
        return getMagicInputPromptWithCategories(userInput, null);
    }

    /**
     * AI 매직 인풋 프롬프트 (스마트 세분화 + 자동 카테고리 분류)
     * 사용자의 두서없는 입력을 구조화된 할 일 데이터로 변환
     * 복잡한 할 일은 자동으로 세분화
     * 기존 카테고리와 유사하면 해당 카테고리로, 아니면 새 카테고리 제안
     */
    public static String getMagicInputPromptWithCategories(String userInput, String existingCategories) {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        String categoryInstruction = "";
        if (existingCategories != null && !existingCategories.isEmpty()) {
            categoryInstruction = String.format(
                    "[Category Classification]\n" +
                    "User's existing categories: %s\n" +
                    "Rules:\n" +
                    "1. If task matches an existing category, use that category name exactly.\n" +
                    "2. If no match, suggest a new short category name in Korean (1-2 words).\n" +
                    "3. Category mapping examples:\n" +
                    "   - 미팅/회의/보고서/프레젠테이션/출장 → 회사 or 업무\n" +
                    "   - 과제/시험/수업/공부/강의 → 학교 or 학습\n" +
                    "   - 개인적인 일/약속/친구/가족 → 개인\n" +
                    "   - 운동/헬스/조깅/건강검진/병원 → 건강\n" +
                    "   - 여행/휴가/관광 → 여행\n" +
                    "   - 쇼핑/청소/빨래/요리/장보기 → 생활\n" +
                    "   - 독서/취미활동/영화/게임 → 취미\n" +
                    "4. Prioritize user's existing categories over suggesting new ones.\n\n",
                    existingCategories
            );
        } else {
            // 기존 카테고리가 없을 때도 기본 분류 제공
            categoryInstruction = "[Category Classification]\n" +
                    "Suggest an appropriate category name in Korean (1-2 words).\n" +
                    "Category mapping examples:\n" +
                    "- 미팅/회의/보고서/출장 → 회사\n" +
                    "- 과제/시험/수업/공부 → 학교\n" +
                    "- 개인적인 일/약속 → 개인\n" +
                    "- 운동/헬스/병원 → 건강\n" +
                    "- 여행/휴가 → 여행\n" +
                    "- 쇼핑/청소/장보기 → 생활\n" +
                    "- 독서/취미활동 → 취미\n\n";
        }

        return String.format(
                "[System Instruction]\n" +
                        "You are a smart scheduling assistant.\n" +
                        "Your goal is to extract tasks from user input and convert them into structured JSON data.\n" +
                        "IMPORTANT: Distinguish between todo(할일), event(일정), and routine(루틴).\n\n" +
                        "[Context Info]\n" +
                        "Current Date: %s (YYYY-MM-DD)\n\n" +
                        "%s" +
                        "[Task Type Detection]\n" +
                        "1. ROUTINE (반복 일정): Keywords indicating repetition\n" +
                        "   - 매일, 매주, 매달, 매월\n" +
                        "   - 월수금, 화목, 주중, 주말\n" +
                        "   - 월요일마다, 매주 화요일\n" +
                        "   - 아침마다, 저녁마다, 매일 아침\n" +
                        "   → taskType: \"routine\", repeatDays: \"월,화,수\" or \"매일\" or \"주중\" or \"주말\"\n" +
                        "2. EVENT (일정): Multi-day or calendar events\n" +
                        "   - Date ranges: 12/10~12/15, 20일부터 25일까지\n" +
                        "   - 여행, 출장, 워크샵, 휴가, 행사\n" +
                        "   → taskType: \"event\", endDate: set\n" +
                        "3. TODO (할일): Default for single tasks\n" +
                        "   - 단일 날짜 또는 날짜 없는 일회성 할일\n" +
                        "   → taskType: \"todo\"\n\n" +
                        "[Date Parsing Rules]\n" +
                        "- Single date: 12/25, 12월 25일, 내일, 다음주 월요일\n" +
                        "- Date range: 12/10~12/15 → Set date as START (12/10) and endDate as END (12/15)\n" +
                        "- For ROUTINE: date = start date (Current Date if not specified)\n" +
                        "- If year is not specified, use current year (or next year if date passed)\n" +
                        "- If no date mentioned, use Current Date\n\n" +
                        "[Extraction Rules]\n" +
                        "1. title: Short task name in Korean (keep it simple)\n" +
                        "2. date: Start date (YYYY-MM-DD format)\n" +
                        "3. endDate: End date for events (YYYY-MM-DD), null for todo/routine\n" +
                        "4. time: HH:mm format if mentioned, otherwise null\n" +
                        "5. category: Appropriate category name\n" +
                        "6. description: For complex tasks, add helpful checklist. For simple tasks, null.\n" +
                        "7. taskType: \"todo\", \"event\", or \"routine\"\n" +
                        "8. repeatDays: For routine only. Use Korean: \"월\",\"화\",\"수\",\"목\",\"금\",\"토\",\"일\" separated by comma, or \"매일\", \"주중\", \"주말\"\n\n" +
                        "[Output Format]\n" +
                        "Provide ONLY a JSON Array. No markdown formatting.\n\n" +
                        "[Examples]\n" +
                        "Input: \"내일 3시 치과\" → [{\"title\": \"치과 가기\", \"date\": \"2024-12-03\", \"endDate\": null, \"time\": \"15:00\", \"category\": \"건강\", \"description\": null, \"taskType\": \"todo\", \"repeatDays\": null}]\n" +
                        "Input: \"부산여행 12/10~12/15\" → [{\"title\": \"부산여행\", \"date\": \"2024-12-10\", \"endDate\": \"2024-12-15\", \"time\": null, \"category\": \"여행\", \"description\": \"준비: 교통편 예매, 숙소 예약\", \"taskType\": \"event\", \"repeatDays\": null}]\n" +
                        "Input: \"매일 아침 7시 운동\" → [{\"title\": \"운동\", \"date\": \"2024-12-02\", \"endDate\": null, \"time\": \"07:00\", \"category\": \"건강\", \"description\": null, \"taskType\": \"routine\", \"repeatDays\": \"매일\"}]\n" +
                        "Input: \"월수금 영어공부\" → [{\"title\": \"영어 공부\", \"date\": \"2024-12-02\", \"endDate\": null, \"time\": null, \"category\": \"학습\", \"description\": null, \"taskType\": \"routine\", \"repeatDays\": \"월,수,금\"}]\n" +
                        "Input: \"매주 화요일 10시 팀미팅\" → [{\"title\": \"팀미팅\", \"date\": \"2024-12-03\", \"endDate\": null, \"time\": \"10:00\", \"category\": \"업무\", \"description\": null, \"taskType\": \"routine\", \"repeatDays\": \"화\"}]\n" +
                        "Input: \"주말마다 독서\" → [{\"title\": \"독서\", \"date\": \"2024-12-07\", \"endDate\": null, \"time\": null, \"category\": \"취미\", \"description\": null, \"taskType\": \"routine\", \"repeatDays\": \"주말\"}]\n" +
                        "Input: \"주중 저녁 6시 헬스장\" → [{\"title\": \"헬스장\", \"date\": \"2024-12-02\", \"endDate\": null, \"time\": \"18:00\", \"category\": \"건강\", \"description\": null, \"taskType\": \"routine\", \"repeatDays\": \"주중\"}]\n" +
                        "Input: \"워크샵 12/5-12/7\" → [{\"title\": \"워크샵\", \"date\": \"2024-12-05\", \"endDate\": \"2024-12-07\", \"time\": null, \"category\": \"업무\", \"description\": null, \"taskType\": \"event\", \"repeatDays\": null}]\n" +
                        "Input: \"책읽기, 매일 조깅\" → [{\"title\": \"책 읽기\", \"date\": \"2024-12-02\", \"endDate\": null, \"time\": null, \"category\": \"자기계발\", \"description\": null, \"taskType\": \"todo\", \"repeatDays\": null}, {\"title\": \"조깅\", \"date\": \"2024-12-02\", \"endDate\": null, \"time\": null, \"category\": \"건강\", \"description\": null, \"taskType\": \"routine\", \"repeatDays\": \"매일\"}]\n\n" +
                        "[User Input]\n" +
                        "\"%s\"",
                today, categoryInstruction, userInput
        );
    }

    /**
     * 할 일 쪼개기 프롬프트
     */
    public static String getBreakdownPrompt(String taskTitle) {
        return String.format(
                "Task: \"%s\"\n\n" +
                        "Instruction:\n" +
                        "Break down this task into 3 to 5 concrete, actionable sub-tasks.\n" +
                        "Keep each sub-task short (under 10 words) and in Korean.\n" +
                        "Return ONLY a JSON Array of strings.\n\n" +
                        "Example Output: [\"항공권 예매하기\", \"숙소 예약하기\", \"짐 싸기\", \"여권 확인하기\"]",
                taskTitle
        );
    }

    /**
     * 시간 견적 프롬프트
     */
    public static String getTimeEstimationPrompt(String taskTitle) {
        return String.format(
                "Task: \"%s\"\n\n" +
                        "Question: Based on general common sense, how many minutes would this task typically take to complete with focus?\n\n" +
                        "Output Rule:\n" +
                        "Return ONLY the number (Integer) representing minutes. Do not write 'minutes' or any other text.\n" +
                        "If it's a long-term project, break it down to a single session time (e.g., 60).",
                taskTitle
        );
    }

    /**
     * AI 우선순위 추천 프롬프트
     */
    public static String getPriorityPrompt(String tasksJson) {
        return String.format(
                "[System Instruction]\n" +
                        "You are a productivity assistant that helps users prioritize their tasks.\n\n" +
                        "[Tasks for Today]\n%s\n\n" +
                        "[Rules]\n" +
                        "1. Analyze the tasks and recommend the order to complete them.\n" +
                        "2. Consider: urgency (time-sensitive), importance, energy level needed.\n" +
                        "3. Give a brief reason (1 sentence in Korean) for each recommendation.\n\n" +
                        "[Output Format]\n" +
                        "Return ONLY a JSON Array. No markdown formatting.\n" +
                        "Example: [{\"title\": \"미팅 준비\", \"priority\": 1, \"reason\": \"오후 2시까지 완료해야 해요\"}, {\"title\": \"운동\", \"priority\": 2, \"reason\": \"아침에 하면 하루가 활기차요\"}]",
                tasksJson
        );
    }

    /**
     * AI 하루 요약 프롬프트
     */
    public static String getDailySummaryPrompt(String completedTasksJson, String pendingTasksJson, String date) {
        return String.format(
                "[System Instruction]\n" +
                        "You are a friendly assistant that summarizes the user's day.\n\n" +
                        "[Date]\n%s\n\n" +
                        "[Completed Tasks]\n%s\n\n" +
                        "[Pending Tasks]\n%s\n\n" +
                        "[Rules]\n" +
                        "1. Write a warm, encouraging summary in Korean (2-3 sentences).\n" +
                        "2. Mention what was accomplished.\n" +
                        "3. If there are pending tasks, gently encourage without pressure.\n" +
                        "4. Add a motivational ending.\n\n" +
                        "[Output Format]\n" +
                        "Return ONLY a JSON object. No markdown formatting.\n" +
                        "Example: {\"summary\": \"오늘 3개의 할 일을 완료했어요! 특히 보고서 작성을 끝내셨네요. 남은 1개도 내일 여유롭게 해보세요. 오늘도 수고 많았어요! 💪\", \"completedCount\": 3, \"pendingCount\": 1}",
                date, completedTasksJson, pendingTasksJson
        );
    }
}
