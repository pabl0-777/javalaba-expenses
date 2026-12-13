package rzp.io.textprocessor;

public class TextProcessor {

    /**
     * Выполняет обработку текста согласно заданию:
     * 1. Инверсия (переворот) всей строки.
     * 2. Чередование регистра символов, начиная с индекса 6 (нижний, верхний...).
     * 3. Клонирование слов, содержащих мягкий знак ('ь' или 'Ь').
     */
    public static String process(String input) {
        if (input == null) return null;
        if (input.isEmpty()) return "";

        // ШАГ 1: ИНВЕРСИЯ СТРОКИ
        StringBuilder sb = new StringBuilder(input).reverse();

        // ШАГ 2: ЧЕРЕДОВАНИЕ РЕГИСТРА (начиная с индекса 6)
        char[] chars = sb.toString().toCharArray();
        for (int i = 6; i < chars.length; i++) {
            int offset = i - 6;

            // Четные смещения (0, 2, 4...) -> Нижний регистр
            // Нечетные смещения (1, 3, 5...) -> Верхний регистр
            if (offset % 2 == 0) {
                chars[i] = Character.toLowerCase(chars[i]);
            } else {
                chars[i] = Character.toUpperCase(chars[i]);
            }
        }
        String processedText = new String(chars);

        // ШАГ 3: КЛОНИРОВАНИЕ СЛОВ С МЯГКИМ ЗНАКОМ
        // Разбиваем по разделителю "_".
        // LIMIT -1 важен: он сохраняет пустые строки в конце массива (если текст заканчивается на _)
        String[] words = processedText.split("_", -1);

        StringBuilder resultBuilder = new StringBuilder();

        for (int i = 0; i < words.length; i++) {
            String word = words[i];

            // ПРОВЕРКА НА МЯГКИЙ ЗНАК
            // Используем toLowerCase(), чтобы поймать и 'ь', и 'Ь' (который мог появиться после смены регистра)
            boolean hasSoftSign = word.toLowerCase().indexOf('ь') != -1;

            if (hasSoftSign) {
                // Если есть мягкий знак — дублируем слово
                resultBuilder.append(word).append(word);
            } else {
                // Иначе оставляем как есть
                resultBuilder.append(word);
            }

            // Добавляем разделитель "_" между словами, но НЕ после последнего элемента
            if (i < words.length - 1) {
                resultBuilder.append("_");
            }
        }

        return resultBuilder.toString();
    }
}