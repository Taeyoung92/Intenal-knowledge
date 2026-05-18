package io.github.tylee.kknowledgeapp.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.tika.exception.TikaException;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.parser.ocr.TesseractOCRConfig;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;
import org.xml.sax.ContentHandler;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TextExtractionService {

    // 노이즈 제거를 위한 정규식 패턴들
    private static final Pattern MULTIPLE_SPACES = Pattern.compile("\\s+");
    // 특수문자 제거 패턴 강화 (문장부호 제외하고 노이즈로 자주 인식되는 문자들)
    private static final Pattern SPECIAL_CHARS = Pattern.compile("[|_\\[\\]\\{\\};<>+=~^$*!@#%&]+");
    // 유효 문자 패턴 (한글, 영어, 숫자, 기본 문장부호) - 이 외에는 노이즈로 간주
    private static final Pattern VALID_CHARS = Pattern.compile("[가-힣a-zA-Z0-9.,()\\-]");
    // 한글 사이의 불필요한 공백 제거용 패턴 (예: "기 본 급" -> "기본급")
    private static final Pattern KOREAN_SPACED = Pattern.compile("(?<=[가-힣])\\s+(?=[가-힣])");

    public String extractText(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            log.error("파일을 찾을 수 없습니다: {}", filePath);
            throw new RuntimeException("File not found at " + filePath);
        }

        // OCR 설정 강화
        TesseractOCRConfig config = new TesseractOCRConfig();
        config.setLanguage("kor+eng");

        // 인식률 향상을 위해 해상도를 400으로 상향 조정
        config.setDensity(400);

        // Page Segmentation Mode (PSM) 설정
        // 6 (단일 블록): 표를 가로줄 단위로 읽어들이기에 적합
        config.setPageSegMode("6");

        ParseContext context = new ParseContext();
        context.set(TesseractOCRConfig.class, config);

        Parser parser = new AutoDetectParser();
        // 텍스트 용량 제한 해제 (-1)
        ContentHandler handler = new BodyContentHandler(-1);

        try (InputStream stream = new FileInputStream(file)) {
            parser.parse(stream, handler, new org.apache.tika.metadata.Metadata(), context);

            String rawContent = handler.toString();
            log.info("OCR 원본 추출 길이: {}", rawContent.length());

            // 텍스트 정제(Cleaning) 수행
            String cleanedContent = cleanText(rawContent);
            log.info("텍스트 정제 후 길이: {}", cleanedContent.length());

            return cleanedContent;

        } catch (Exception e) {
            log.error("텍스트 추출 중 오류 발생: {}", filePath, e);
            throw new RuntimeException("Failed to extract text", e);
        }
    }

    /**
     * OCR 결과의 품질을 높이기 위한 후처리 로직
     */
    private String cleanText(String text) {
        if (text == null) return "";

        return Arrays.stream(text.split("\n")) // 줄 단위로 분리
                .map(this::cleanLine)          // 각 줄 정제
                .filter(this::isValidLine)     // 쓰레기 라인 제거
                .collect(Collectors.joining("\n")); // 다시 합치기
    }

    private String cleanLine(String line) {
        // 1. 표 테두리 및 노이즈 특수문자 제거
        String cleaned = SPECIAL_CHARS.matcher(line).replaceAll(" ");

        // 2. 한글 자모 사이의 공백 제거 (OCR 흔한 오류 수정)
        // 예: "기 본 급" -> "기본급"
        cleaned = KOREAN_SPACED.matcher(cleaned).replaceAll("");

        // 3. 연속된 공백 하나로 축소
        cleaned = MULTIPLE_SPACES.matcher(cleaned).replaceAll(" ");

        // 4. 괄호 주변 공백 정리 (예: "급 여 ( 연 봉 )" -> "급여(연봉)")
        cleaned = cleaned.replaceAll("\\s*\\(\\s*", "(").replaceAll("\\s*\\)\\s*", ")");

        return cleaned.trim();
    }

    /**
     * 해당 줄이 유효한 텍스트인지 판단하는 필터
     * - 너무 짧거나, 특수문자 비중이 높은 줄은 버립니다.
     */
    private boolean isValidLine(String line) {
        // 2글자 미만은 버리되, 숫자가 포함된 경우는(예: '2A') 급여 정보일 수 있으므로 주의
        // 여기서는 안전하게 2글자 미만만 제거합니다.
        if (line.length() < 2) return false;

        long validCharCount = line.chars()
                .filter(c -> VALID_CHARS.matcher(String.valueOf((char) c)).find())
                .count();

        // 유효 문자(한글/영어/숫자) 비율이 50% 미만이면 노이즈로 간주하고 버림
        // 예: "TIMI CLCleol o" 같은 이상한 영어 조합이나 "^^^..." 같은 줄 제거
        return (double) validCharCount / line.length() >= 0.5;
    }
}