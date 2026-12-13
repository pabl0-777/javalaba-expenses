package rzp.binary.processor;

import java.io.*;

public class BinaryProcessor {

    /**
     * Читает 3 переменные (long, byte, int) из входного файла,
     * выполняет над ними арифметические операции и записывает результаты в выходной файл.
     */
    public static void process(String inputPath, String outputPath) throws IOException {
        // Используем DataInputStream для удобного чтения примитивов
        try (DataInputStream dis = new DataInputStream(new FileInputStream(inputPath));
             DataOutputStream dos = new DataOutputStream(new FileOutputStream(outputPath))) {

            // 1. Считываем long, умножаем на 157
            long valLong = dis.readLong();
            long resLong = valLong * 157;

            // 2. Считываем byte, вычитаем 157
            // readByte() возвращает byte, но для вычислений лучше использовать int, чтобы не было проблем со знаками,
            // хотя для XOR и простой арифметики byte тоже ок.
            byte valByte = dis.readByte();
            // Грубый каст обратно в byte, так как результат вычисления может не влезть в byte
            byte resByte = (byte) (valByte - 157);

            // 3. Считываем int, прибавляем 157
            int valInt = dis.readInt();
            int resInt = valInt + 157;

            // Записываем результаты в том же порядке и типах
            dos.writeLong(resLong);
            dos.writeByte(resByte);
            dos.writeInt(resInt);

            System.out.println("Обработка завершена.");
            System.out.printf("Long: %d -> %d%n", valLong, resLong);
            System.out.printf("Byte: %d -> %d%n", valByte, resByte);
            System.out.printf("Int: %d -> %d%n", valInt, resInt);
        }
    }
}