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

public class SynonymsDemo3 {

    // 合并阈值配置：至少2个重叠词才合并（可灵活调整）
    private static final int MERGE_OVERLAP_THRESHOLD = 2;
    private static final int restoreThreshold = 10;


    public static void main(String[] args) {
        String path = "/`Users/zcy1/Documents/work_document/ES 业务资料/ES 需求/同近义词优化合并/真线原文/同近义词数据-真线.txt";
        // 读取文件
        JSONObject jsonObject = readFIle2JSONObject(path);
        // 解析成近义词词典
        List<SynonymDictDTO> readResult = analyzeJson(jsonObject);

        // 执行合并（核心：2个重叠词才合并，记录合并前完整DTO）
        List<SynonymDictDTO> mergedResult = mergeByOverlapWord(readResult);

        // 校验合并前后词汇总数一致性
        Set<String> sourceWord = Sets.newHashSet();
        for (SynonymDictDTO synonymDictDTO : readResult) {
            sourceWord.addAll(synonymDictDTO.getWords());
        }
        Set<String> resWord = Sets.newHashSet();
        for (SynonymDictDTO synonymDictDTO : mergedResult) {
            resWord.addAll(synonymDictDTO.getWords());
        }
        System.out.println("合并前后词汇总数是否一致：" + (sourceWord.size() == resWord.size()));

        // 指定恢复阈值，将合并后超阈值的数据恢复为原始信息
        List<SynonymDictDTO> finalResult = restoreOverThresholdData(mergedResult, readResult, restoreThreshold);

        // 排序输出最终结果
        finalResult = finalResult.stream()
                .sorted(Comparator.comparingInt(SynonymDictDTO::getWordsSize).reversed())
                .map(x -> {
                    x.setMergedSourceDtos(null);
                    return x;
                })
                .collect(Collectors.toList());
//        System.out.println(JSONObject.toJSONString(finalResult));
        /*finalResult.forEach(x -> {
            System.out.println(x.isRestoredFromOverThreshold + " " + x.getWords() + "\r");
        });*/

        System.out.println(finalResult.size());
        System.out.println(readResult.size());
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
            SynonymDictDTO synonymDictDTO = new SynonymDictDTO();
            JSONObject obj = ((JSONObject) element);
            JSONObject sourceObj = obj.getJSONObject("_source");
            if (sourceObj == null) {
                continue;
            }

            String id = sourceObj.getString("id");
            String words = sourceObj.getString("words");
            String deleted = sourceObj.getString("deleted");

            synonymDictDTO.setDeleted(deleted);
            synonymDictDTO.setId(id);
            // 原始元数据默认标记为：非恢复状态（后续超阈值恢复时会修改为true）
            synonymDictDTO.setIsRestoredFromOverThreshold(false);
            if (words != null && !words.trim().isEmpty()) {
                synonymDictDTO.setWords(Sets.newHashSet(JSONObject.parseArray(words, String.class)));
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

    // 组内数据结构：存储合并后的词汇、基础字段、合并前完整DTO对象
    static class MergeGroup {
        Set<String> allWords;                  // 组内所有去重词汇
        SynonymDictDTO baseDto;                // 组内基础字段（保留第一条DTO的id/deleted等）
        List<SynonymDictDTO> mergedSourceDtos; // 存储合并前的完整数据对象

        public MergeGroup() {
            this.allWords = new HashSet<>();
            this.mergedSourceDtos = new ArrayList<>();
        }
    }

    // 扩展后的DTO实体类（核心新增：是否为超阈值恢复的元数据标记）
    public static class SynonymDictDTO {
        private String id;
        private Set<String> words;
        private String deleted;
        private List<SynonymDictDTO> mergedSourceDtos; // 合并前的完整数据对象列表
        // 核心新增：标记字段 - 是否是超出阈值后恢复的原始元数据
        // true = 超阈值恢复的元数据；false = 正常合并结果 / 未参与合并的原始数据
        private boolean isRestoredFromOverThreshold;

        // 空构造
        public SynonymDictDTO() {}

        // 全参构造（便于测试）
        public SynonymDictDTO(String id, Set<String> words, String deleted) {
            this.id = id;
            this.words = words;
            this.deleted = deleted;
            this.mergedSourceDtos = new ArrayList<>();
            this.isRestoredFromOverThreshold = false; // 默认非恢复状态
        }

        // getter/setter（包含新增标记字段）
        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public Set<String> getWords() {
            return words;
        }

        public Integer getWordsSize() {
            if (words == null || words.isEmpty()) {
                return 0;
            }
            return words.size();
        }

        public void setWords(Set<String> words) {
            this.words = words;
        }

        public String getDeleted() {
            return deleted;
        }

        public void setDeleted(String deleted) {
            this.deleted = deleted;
        }

        public List<SynonymDictDTO> getMergedSourceDtos() {
            return mergedSourceDtos;
        }

        public void setMergedSourceDtos(List<SynonymDictDTO> mergedSourceDtos) {
            this.mergedSourceDtos = mergedSourceDtos;
        }

        public boolean isRestoredFromOverThreshold() {
            return isRestoredFromOverThreshold;
        }

        public void setIsRestoredFromOverThreshold(boolean isRestoredFromOverThreshold) {
            this.isRestoredFromOverThreshold = isRestoredFromOverThreshold;
        }

        // 重写toString：打印标记字段，清晰区分是否为恢复的元数据
        @Override
        public String toString() {
            // 提取合并前DTO的ID，简化打印
            List<String> sourceIds = mergedSourceDtos.stream()
                    .map(SynonymDictDTO::getId)
                    .collect(Collectors.toList());

            return "SynonymDictDTO{" +
                    "id='" + id + '\'' +
                    ", words=" + words +
                    ", deleted='" + deleted + '\'' +
                    ", isRestoredFromOverThreshold=" + isRestoredFromOverThreshold + // 打印标记状态
                    ", mergedSourceIds=" + sourceIds +
                    ", mergedSourceCount=" + mergedSourceDtos.size() +
                    '}';
        }

        /**
         * 实例深拷贝方法（解决流式调用报错问题）
         */
        public SynonymDictDTO copyDto() {
            SynonymDictDTO target = new SynonymDictDTO();
            target.setId(this.getId());
            target.setDeleted(this.getDeleted());
            target.setIsRestoredFromOverThreshold(this.isRestoredFromOverThreshold()); // 拷贝标记状态
            target.setMergedSourceDtos(new ArrayList<>());
            // 深拷贝words集合
            if (this.getWords() != null) {
                target.setWords(new HashSet<>(this.getWords()));
            } else {
                target.setWords(new HashSet<>());
            }
            return target;
        }
    }

    /**
     * 核心方法：合并存在至少2个重叠词的 SynonymDictDTO 列表
     */
    public static List<SynonymDictDTO> mergeByOverlapWord(List<SynonymDictDTO> rawDtoList) {
        if (rawDtoList == null || rawDtoList.isEmpty()) {
            return Collections.emptyList();
        }

        for (SynonymDictDTO dto : rawDtoList) {
            Set<String> cleanWords = cleanWords(dto.getWords());

            if (cleanWords.isEmpty()) {
                addNoWordGroup(dto);
                continue;
            }

            List<String> matchedGroupIds = findMatchedGroups(cleanWords);

            if (matchedGroupIds.isEmpty()) {
                createNewGroup(dto, cleanWords);
            } else {
                mergeMatchedGroups(matchedGroupIds, dto, cleanWords);
            }
        }

        List<SynonymDictDTO> result = convertGroupsToDto();
        GROUP_MAP.clear();
        return result;
    }

    /**
     * 查找所有与当前词汇重叠≥2个的分组ID
     */
    private static List<String> findMatchedGroups(Set<String> currentWords) {
        List<String> matchedIds = new ArrayList<>();
        for (Map.Entry<String, MergeGroup> entry : GROUP_MAP.entrySet()) {
            String groupId = entry.getKey();
            MergeGroup group = entry.getValue();

            Set<String> intersection = new HashSet<>(currentWords);
            intersection.retainAll(group.allWords);
            if (intersection.size() >= MERGE_OVERLAP_THRESHOLD) {
                matchedIds.add(groupId);
            }
        }
        return matchedIds;
    }

    /**
     * 核心功能：恢复合并后超过指定阈值的数据为原始信息（并标记恢复状态）
     */
    public static List<SynonymDictDTO> restoreOverThresholdData(List<SynonymDictDTO> mergedResult,
                                                                List<SynonymDictDTO> rawResult,
                                                                int restoreThreshold) {
        if (mergedResult == null || mergedResult.isEmpty()) {
            return new ArrayList<>();
        }

        List<SynonymDictDTO> finalResult = new ArrayList<>();

        for (SynonymDictDTO mergedDto : mergedResult) {
            int wordCount = mergedDto.getWordsSize();
            // 未超阈值：保留合并结果，标记为非恢复状态（默认false，无需修改）
            if (wordCount <= restoreThreshold) {
                finalResult.add(mergedDto);
                continue;
            }

            // 超阈值：提取合并前原始DTO，标记为「恢复的元数据」
            List<SynonymDictDTO> sourceDtos = mergedDto.getMergedSourceDtos();
            if (sourceDtos == null || sourceDtos.isEmpty()) {
                finalResult.add(mergedDto);
                continue;
            }

            // 遍历原始DTO，设置恢复标记并添加到最终结果
            for (SynonymDictDTO sourceDto : sourceDtos) {
                // 关键：将恢复的元数据标记为 true
                sourceDto.setIsRestoredFromOverThreshold(true);
                finalResult.add(sourceDto);
            }
        }

        return finalResult;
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
     * 处理无words的DTO，单独分组
     */
    private static void addNoWordGroup(SynonymDictDTO dto) {
        String groupId = "no_word_" + dto.getId();
        MergeGroup group = new MergeGroup();
        group.baseDto = dto.copyDto();
        group.mergedSourceDtos.add(dto.copyDto());
        GROUP_MAP.put(groupId, group);
    }

    /**
     * 新建分组
     */
    private static void createNewGroup(SynonymDictDTO dto, Set<String> cleanWords) {
        String groupId = "group_" + (groupIdSeq++);
        MergeGroup newGroup = new MergeGroup();
        newGroup.allWords.addAll(cleanWords);
        newGroup.baseDto = dto.copyDto();
        newGroup.mergedSourceDtos.add(dto.copyDto());
        GROUP_MAP.put(groupId, newGroup);
    }

    /**
     * 合并所有匹配的分组为一个目标组
     */
    private static void mergeMatchedGroups(List<String> matchedGroupIds, SynonymDictDTO dto, Set<String> cleanWords) {
        String targetGroupId = matchedGroupIds.get(0);
        MergeGroup targetGroup = GROUP_MAP.get(targetGroupId);

        for (int i = 1; i < matchedGroupIds.size(); i++) {
            String mergeGroupId = matchedGroupIds.get(i);
            MergeGroup mergeGroup = GROUP_MAP.get(mergeGroupId);

            targetGroup.allWords.addAll(mergeGroup.allWords);
            targetGroup.mergedSourceDtos.addAll(mergeGroup.mergedSourceDtos);
            GROUP_MAP.remove(mergeGroupId);
        }

        targetGroup.allWords.addAll(cleanWords);
        targetGroup.mergedSourceDtos.add(dto.copyDto());
    }

    /**
     * 将分组转换为最终的DTO列表
     */
    private static List<SynonymDictDTO> convertGroupsToDto() {
        List<SynonymDictDTO> result = new ArrayList<>();
        for (MergeGroup group : GROUP_MAP.values()) {
            SynonymDictDTO finalDto = group.baseDto.copyDto();
            finalDto.setWords(new HashSet<>(group.allWords));
            // 嵌套深拷贝，保留标记状态
            List<SynonymDictDTO> sourceDtosCopy = group.mergedSourceDtos.stream()
                    .map(SynonymDictDTO::copyDto)
                    .collect(Collectors.toList());
            finalDto.setMergedSourceDtos(sourceDtosCopy);
            result.add(finalDto);
        }
        return result;
    }
}