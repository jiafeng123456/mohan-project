package com.example.mohanproject.application.service.test;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

public class SynonymsDemo2 {

    // 合并阈值：至少N个词重叠才合并，可灵活配置
    private static final int MERGE_OVERLAP_THRESHOLD = 2;

    public static void main(String[] args) {
        String path = "/Users/zcy1/Documents/work_document/ES 业务资料/ES 需求/同近义词优化合并/真线原文/同近义词数据-真线.txt";
        // 读取文件
        JSONObject jsonObject = readFIle2JSONObject(path);
        if (jsonObject == null) {
            System.err.println("文件读取或解析失败，终止执行");
            return;
        }
        // 解析成近义词词典
        List<SynonymDictDTO> readResult = analyzeJson(jsonObject);
        if (readResult.isEmpty()) {
            System.err.println("解析后无有效同近义词数据");
            return;
        }

        // 执行合并（核心：至少2个词重叠才合并）
        List<SynonymDictDTO> mergedResult = mergeByOverlapWord(readResult);

        // 校验词汇总数一致性
        Set<String> sourceWord = Sets.newHashSet();
        readResult.forEach(dto -> sourceWord.addAll(dto.getWords()));
        Set<String> resWord = Sets.newHashSet();
        mergedResult.forEach(dto -> resWord.addAll(dto.getWords()));
        System.out.println("合并前后词汇总数是否一致：" + (sourceWord.size() == resWord.size()));

        // 过滤并排序结果（保留词数>3的前100条）
        mergedResult = mergedResult.stream()
                .map(x -> {
                    x.setMergedSourceDtos(null);
                    return x;
                })
                .sorted(Comparator.comparingInt(SynonymDictDTO::getWordsSize).reversed())
//                .filter(x -> x.getWordsSize() > 3)
                .collect(Collectors.toList());

        System.out.println(JSONObject.toJSONString(mergedResult));
//        List<SynonymDictDTO> partyList = mergedResult.size() >= 100 ? mergedResult.subList(0, 100) : mergedResult;
//        System.out.println("合并后前100条数据：" + JSONObject.toJSONString(partyList));
    }

    /**
     * 读取文件并转换为JSONObject
     */
    public static JSONObject readFIle2JSONObject(String filePath) {
        try {
            byte[] fileBytes = Files.readAllBytes(Paths.get(filePath));
            String fileContent = new String(fileBytes, StandardCharsets.UTF_8);
            return JSONObject.parseObject(fileContent);
        } catch (IOException e) {
            System.err.println("文件读取失败：" + e.getMessage());
            e.printStackTrace();
        } catch (com.alibaba.fastjson.JSONException e) {
            System.err.println("JSON格式解析失败：" + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 解析JSON为SynonymDictDTO列表
     */
    public static List<SynonymDictDTO> analyzeJson(JSONObject jsonObject) {
        List<SynonymDictDTO> readSynonymDictDTOS = Lists.newArrayList();
        if (jsonObject == null || !jsonObject.containsKey("hits")) {
            return readSynonymDictDTOS;
        }

        JSONArray jsonArray = jsonObject.getJSONObject("hits").getJSONArray("hits");
        for (Object element : jsonArray) {
            JSONObject obj = (JSONObject) element;
            JSONObject source = obj.getJSONObject("_source");
            if (source == null) {
                continue;
            }

            SynonymDictDTO synonymDictDTO = new SynonymDictDTO();
            synonymDictDTO.setId(source.getString("id"));
            synonymDictDTO.setDeleted(source.getString("deleted"));

            // 解析words并去重
            String wordsStr = source.getString("words");
            if (wordsStr != null && !wordsStr.isEmpty()) {
                synonymDictDTO.setWords(Sets.newHashSet(JSONObject.parseArray(wordsStr, String.class)));
            } else {
                synonymDictDTO.setWords(new HashSet<>());
            }
            readSynonymDictDTOS.add(synonymDictDTO);
        }
        return readSynonymDictDTOS;
    }

    // 分组存储：key=分组标识，value=组内合并数据
    private static final Map<String, MergeGroup> GROUP_MAP = new HashMap<>();
    private static long groupIdSeq = 0; // 分组ID生成器

    /**
     * 组内数据结构：增强存储完整原始对象
     */
    static class MergeGroup {
        Set<String> allWords;                  // 组内所有去重词汇
        SynonymDictDTO baseDto;                // 组内基础字段（保留第一条DTO的id/deleted等）
        List<SynonymDictDTO> mergedSourceDtos; // 存储所有参与合并的原始完整对象

        public MergeGroup() {
            this.allWords = new HashSet<>();
            this.mergedSourceDtos = new ArrayList<>();
        }
    }

    /**
     * 扩展后的DTO实体类
     */
    public static class SynonymDictDTO {
        private String id;
        private Set<String> words;
        private String deleted;
        private List<SynonymDictDTO> mergedSourceDtos; // 所有参与合并的原始完整对象

        public SynonymDictDTO() {}

        public SynonymDictDTO(String id, Set<String> words, String deleted) {
            this.id = id;
            this.words = words;
            this.deleted = deleted;
            this.mergedSourceDtos = new ArrayList<>();
        }

        // Getter & Setter
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public Set<String> getWords() { return words; }
        public void setWords(Set<String> words) { this.words = words; }
        public String getDeleted() { return deleted; }
        public void setDeleted(String deleted) { this.deleted = deleted; }
        public List<SynonymDictDTO> getMergedSourceDtos() { return mergedSourceDtos; }
        public void setMergedSourceDtos(List<SynonymDictDTO> mergedSourceDtos) { this.mergedSourceDtos = mergedSourceDtos; }

        /**
         * 获取词汇数量
         */
        public Integer getWordsSize() {
            return words == null ? 0 : words.size();
        }

        /**
         * 深拷贝方法
         */
        public SynonymDictDTO deepCopy() {
            SynonymDictDTO copy = new SynonymDictDTO();
            copy.setId(this.id);
            copy.setDeleted(this.deleted);
            copy.setWords(this.words == null ? new HashSet<>() : new HashSet<>(this.words));
            copy.setMergedSourceDtos(new ArrayList<>());
            return copy;
        }

        @Override
        public String toString() {
            List<String> sourceIds = mergedSourceDtos.stream()
                    .map(SynonymDictDTO::getId)
                    .collect(Collectors.toList());
            return "SynonymDictDTO{" +
                    "id='" + id + '\'' +
                    ", words=" + words +
                    ", deleted='" + deleted + '\'' +
                    ", mergedSourceIds=" + sourceIds +
                    ", mergedSourceDtosCount=" + mergedSourceDtos.size() +
                    '}';
        }
    }

    /**
     * 核心方法：合并存在至少2个重叠词的 SynonymDictDTO 列表
     */
    public static List<SynonymDictDTO> mergeByOverlapWord(List<SynonymDictDTO> rawDtoList) {
        if (rawDtoList == null || rawDtoList.isEmpty()) {
            return Collections.emptyList();
        }

        // 遍历每条原始DTO，动态分组合并
        for (SynonymDictDTO dto : rawDtoList) {
            SynonymDictDTO dtoCopy = dto.deepCopy();
            Set<String> cleanWords = cleanWords(dtoCopy.getWords());

            // 处理无有效词汇的DTO
            if (cleanWords.isEmpty()) {
                addNoWordGroup(dtoCopy);
                continue;
            }

            // 查找所有与当前DTO词汇重叠≥2个的分组（核心修改点）
            List<String> matchedGroupIds = findMatchedGroups(cleanWords);

            // 合并分组
            if (matchedGroupIds.isEmpty()) {
                createNewGroup(dtoCopy, cleanWords);
            } else {
                mergeMatchedGroups(matchedGroupIds, dtoCopy, cleanWords);
            }
        }

        // 转换分组为最终DTO列表
        List<SynonymDictDTO> result = convertGroupsToDto();
        // 清空缓存
        GROUP_MAP.clear();
        return result;
    }

    /**
     * 清洗词汇：去空值、去首尾空格、去重
     */
    private static Set<String> cleanWords(Set<String> originalWords) {
        Set<String> cleanWords = new HashSet<>();
        if (originalWords == null) {
            return cleanWords;
        }
        for (String word : originalWords) {
            if (word != null && !word.trim().isEmpty()) {
                cleanWords.add(word.trim());
            }
        }
        return cleanWords;
    }

    /**
     * 处理无有效词汇的DTO，单独分组
     */
    private static void addNoWordGroup(SynonymDictDTO dtoCopy) {
        String groupId = "no_word_" + dtoCopy.getId();
        MergeGroup group = new MergeGroup();
        group.baseDto = dtoCopy.deepCopy();
        group.mergedSourceDtos.add(dtoCopy);
        GROUP_MAP.put(groupId, group);
    }

    /**
     * 查找所有与当前词汇重叠≥2个的分组ID（核心修改：阈值判断）
     */
    private static List<String> findMatchedGroups(Set<String> currentWords) {
        List<String> matchedIds = new ArrayList<>();
        for (Map.Entry<String, MergeGroup> entry : GROUP_MAP.entrySet()) {
            String groupId = entry.getKey();
            MergeGroup group = entry.getValue();

            // 计算交集并判断是否达到合并阈值（≥2个重叠词）
            Set<String> intersection = new HashSet<>(currentWords);
            intersection.retainAll(group.allWords);
            if (intersection.size() >= MERGE_OVERLAP_THRESHOLD) {
                matchedIds.add(groupId);
            }
        }
        return matchedIds;
    }

    /**
     * 新建分组
     */
    private static void createNewGroup(SynonymDictDTO dtoCopy, Set<String> cleanWords) {
        String groupId = "group_" + (groupIdSeq++);
        MergeGroup newGroup = new MergeGroup();
        newGroup.allWords.addAll(cleanWords);
        newGroup.baseDto = dtoCopy.deepCopy();
        newGroup.mergedSourceDtos.add(dtoCopy);
        GROUP_MAP.put(groupId, newGroup);
    }

    /**
     * 合并所有匹配的分组为一个目标组
     */
    private static void mergeMatchedGroups(List<String> matchedGroupIds, SynonymDictDTO dtoCopy, Set<String> cleanWords) {
        // 选第一个分组作为目标组
        String targetGroupId = matchedGroupIds.get(0);
        MergeGroup targetGroup = GROUP_MAP.get(targetGroupId);

        // 合并其他匹配分组的词汇和原始对象
        for (int i = 1; i < matchedGroupIds.size(); i++) {
            String mergeGroupId = matchedGroupIds.get(i);
            MergeGroup mergeGroup = GROUP_MAP.get(mergeGroupId);

            targetGroup.allWords.addAll(mergeGroup.allWords);
            targetGroup.mergedSourceDtos.addAll(mergeGroup.mergedSourceDtos);
            GROUP_MAP.remove(mergeGroupId);
        }

        // 加入当前DTO的词汇和原始对象
        targetGroup.allWords.addAll(cleanWords);
        targetGroup.mergedSourceDtos.add(dtoCopy);
    }

    /**
     * 将分组转换为最终的DTO列表
     */
    private static List<SynonymDictDTO> convertGroupsToDto() {
        List<SynonymDictDTO> result = new ArrayList<>();
        for (MergeGroup group : GROUP_MAP.values()) {
            SynonymDictDTO finalDto = group.baseDto.deepCopy();
            finalDto.setWords(new HashSet<>(group.allWords));
            // 深拷贝原始对象列表，避免引用篡改
            List<SynonymDictDTO> sourceDtosCopy = group.mergedSourceDtos.stream()
                    .map(SynonymDictDTO::deepCopy)
                    .collect(Collectors.toList());
            finalDto.setMergedSourceDtos(sourceDtosCopy);
            result.add(finalDto);
        }
        return result;
    }
}