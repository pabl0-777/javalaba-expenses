package rzp.collections.dictionary;

import java.util.*;

public class Dictionary {
    private final Map<String, List<String>> data;

    public Dictionary() {
        this.data = new HashMap<>();
        initDictionary();
    }

    private void initDictionary() {
        data.put("Green", Arrays.asList("Зелёный", "Зелень", "Трава"));
        data.put("Table", Arrays.asList("Таблица", "Стол", "Доска", "Расписание"));
        data.put("Window", Arrays.asList("Окно", "Витрина"));
        data.put("Dog", Collections.singletonList("Собака"));
        data.put("Cat", Collections.singletonList("Кот"));
    }

    /**
     * Прямой перевод: Английское -> Список русских
     */
    public List<String> translate(String word) {
        return data.get(word);
    }

    /**
     * Обратный перевод: Русское -> Английское (Доп. задание)
     */
    public String translateReverse(String translation) {
        for (Map.Entry<String, List<String>> entry : data.entrySet()) {
            if (entry.getValue().contains(translation)) {
                return entry.getKey();
            }
        }
        return null;
    }
}