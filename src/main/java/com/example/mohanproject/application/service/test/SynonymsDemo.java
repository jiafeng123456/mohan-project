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

public class SynonymsDemo {

    public static void main(String[] args) {
        String path = "/Users/zcy1/Documents/work_document/ES 业务资料/ES 需求/同近义词优化合并/真线原文/同近义词数据-真线.txt";
        // 读取文件
        JSONObject jsonObject = readFIle2JSONObject(path);
        // 解析成近义词 词典
        List<SynonymDictDTO> readResult = analyzeJson(jsonObject);

        // 执行合并
        List<SynonymDictDTO> mergedResult = mergeByOverlapWord(readResult);


        Set<String> sourceWord = Sets.newHashSet();
        for (SynonymDictDTO synonymDictDTO : readResult) {
            sourceWord.addAll(synonymDictDTO.getWords());
        }

        Set<String> resWord = Sets.newHashSet();
        for (SynonymDictDTO synonymDictDTO : mergedResult) {
            resWord.addAll(synonymDictDTO.getWords());
        }

        System.out.println(sourceWord.size() == resWord.size());


        mergedResult = mergedResult.stream()
                .sorted(Comparator.comparingInt(SynonymDictDTO::getWordsSize).reversed())
//                .filter(x -> x.getWordsSize() > 3)
                .collect(Collectors.toList());
        System.out.println(JSONObject.toJSONString(mergedResult));


//        List<SynonymDictDTO> partyList = mergedResult.subList(0, 100);
//        System.out.println(JSONObject.toJSONString(partyList));

//        // 输出结果
//        System.out.println("合并后DTO列表：");
//        for (SynonymDictDTO dto : mergedResult) {
//            System.out.println(dto);
//        }
    }

    public static JSONObject readFIle2JSONObject(String filePath){
        try {
            // 步骤1：读取文件字节数组（JDK 8及以上通用）
            byte[] fileBytes = Files.readAllBytes(Paths.get(filePath));

            // 步骤2：字节数组转字符串（指定UTF-8编码避免乱码）
            String fileContent = new String(fileBytes, StandardCharsets.UTF_8);

            // 步骤3：转换为JSONObject
            JSONObject jsonObject = JSONObject.parseObject(fileContent);
            return jsonObject;
        } catch (IOException e) {
            System.err.println("文件读取失败：" + e.getMessage());
            e.printStackTrace();
        } catch (com.alibaba.fastjson.JSONException e) {
            System.err.println("JSON格式解析失败：" + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    public static List<SynonymDictDTO> analyzeJson(JSONObject jsonObject){
        JSONArray jsonArray =  jsonObject.getJSONObject("hits").getJSONArray("hits");
        List<SynonymDictDTO> readSynonymDictDTOS = Lists.newArrayList();
        for (Object element:jsonArray){
            SynonymDictDTO synonymDictDTO = new SynonymDictDTO();
            JSONObject obj = ((JSONObject) element);
            String id = obj.getJSONObject("_source").getString("id");
            String words = obj.getJSONObject("_source").getString("words");
            String deleted = obj.getJSONObject("_source").getString("deleted");
            synonymDictDTO.setDeleted(deleted);
            synonymDictDTO.setWords(Sets.newHashSet(JSONObject.parseArray(words, String.class)));
            synonymDictDTO.setId(id);
            readSynonymDictDTOS.add(synonymDictDTO);
        }
        return readSynonymDictDTOS;
    }

    // 分组存储：key=分组标识，value=组内合并数据
    private static final Map<String, MergeGroup> GROUP_MAP = new HashMap<>();
    private static long groupIdSeq = 0; // 分组ID生成器

    // 组内数据结构：存储合并后的词汇、基础字段、原始来源ID
    static class MergeGroup {
        Set<String> allWords;          // 组内所有去重词汇
        SynonymDictDTO baseDto;        // 组内基础字段（保留第一条DTO的id/deleted等）
        Set<String> mergedSourceIds;   // 记录所有参与合并的原始DTO的ID（核心：标记来源）

        public MergeGroup() {
            this.allWords = new HashSet<>();
            this.mergedSourceIds = new HashSet<>();
        }
    }

    // 扩展后的DTO实体类（新增mergedSourceIds字段）
    public static class SynonymDictDTO {
        private String id;
        private Set<String> words;
        private String deleted;
        private Set<String> mergedSourceIds; // 新增：标记合并来源的原始ID

        // 空构造
        public SynonymDictDTO() {}

        // 全参构造（便于测试）
        public SynonymDictDTO(String id, Set<String> words, String deleted) {
            this.id = id;
            this.words = words;
            this.deleted = deleted;
            this.mergedSourceIds = new HashSet<>(); // 初始化空集合
        }

        // getter/setter（必须包含新增字段）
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
            if (words == null || words.isEmpty()){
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

        public Set<String> getMergedSourceIds() {
            return mergedSourceIds;
        }

        public void setMergedSourceIds(Set<String> mergedSourceIds) {
            this.mergedSourceIds = mergedSourceIds;
        }

        // 重写toString：打印来源ID，便于查看
        @Override
        public String toString() {
            return "SynonymDictDTO{" +
                    "id='" + id + '\'' +
                    ", words=" + words +
                    ", deleted='" + deleted + '\'' +
                    ", mergedSourceIds=" + mergedSourceIds + // 新增打印来源ID
                    '}';
        }
    }

    /**
     * 核心方法：合并存在重叠词的 SynonymDictDTO 列表（标记合并来源）
     * @param rawDtoList 原始DTO列表
     * @return 合并后的DTO列表（含来源ID标记）
     */
    public static List<SynonymDictDTO> mergeByOverlapWord(List<SynonymDictDTO> rawDtoList) {
        // 校验入参
        if (rawDtoList == null || rawDtoList.isEmpty()) {
            return Collections.emptyList();
        }

        // 遍历每条原始DTO，动态分组合并
        for (SynonymDictDTO dto : rawDtoList) {
            // 1. 清洗当前DTO的words（去空值、去空格）
            Set<String> cleanWords = cleanWords(dto.getWords());

            // 2. 处理无words的DTO（单独分组，标记自身为来源）
            if (cleanWords.isEmpty()) {
                addNoWordGroup(dto);
                continue;
            }

            // 3. 查找所有与当前DTO词汇重叠的分组
            List<String> matchedGroupIds = findMatchedGroups(cleanWords);

            // 4. 合并分组（无匹配则新建，有匹配则合并为一个组）
            if (matchedGroupIds.isEmpty()) {
                // 无重叠分组 → 新建分组，记录当前DTO为来源
                createNewGroup(dto, cleanWords);
            } else {
                // 有重叠分组 → 合并所有匹配分组 + 当前DTO，汇总来源ID
                mergeMatchedGroups(matchedGroupIds, dto, cleanWords);
            }
        }

        // 5. 将分组转换为最终的DTO列表（赋值来源ID）
        List<SynonymDictDTO> result = convertGroupsToDto();

        // 清空分组缓存，释放内存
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
     * 处理无words的DTO，单独分组（标记自身为来源）
     */
    private static void addNoWordGroup(SynonymDictDTO dto) {
        String groupId = "no_word_" + dto.getId();
        MergeGroup group = new MergeGroup();
        group.baseDto = copyDto(dto);
        group.mergedSourceIds.add(dto.getId()); // 记录自身为来源
        GROUP_MAP.put(groupId, group);
    }

    /**
     * 查找所有与当前词汇重叠的分组ID
     */
    private static List<String> findMatchedGroups(Set<String> currentWords) {
        List<String> matchedIds = new ArrayList<>();
        for (Map.Entry<String, MergeGroup> entry : GROUP_MAP.entrySet()) {
            String groupId = entry.getKey();
            MergeGroup group = entry.getValue();

            // 计算交集：有任意重叠词则匹配
            Set<String> intersection = new HashSet<>(currentWords);
            intersection.retainAll(group.allWords);
            if (!intersection.isEmpty()) {
                matchedIds.add(groupId);
            }
        }
        return matchedIds;
    }

    /**
     * 新建分组（记录当前DTO为来源）
     */
    private static void createNewGroup(SynonymDictDTO dto, Set<String> cleanWords) {
        String groupId = "group_" + (groupIdSeq++);
        MergeGroup newGroup = new MergeGroup();
        newGroup.allWords.addAll(cleanWords);
        newGroup.baseDto = copyDto(dto);
        newGroup.mergedSourceIds.add(dto.getId()); // 记录当前DTO为来源
        GROUP_MAP.put(groupId, newGroup);
    }

    /**
     * 合并所有匹配的分组为一个目标组，汇总来源ID
     */
    private static void mergeMatchedGroups(List<String> matchedGroupIds, SynonymDictDTO dto, Set<String> cleanWords) {
        // 选第一个分组作为目标组
        String targetGroupId = matchedGroupIds.get(0);
        MergeGroup targetGroup = GROUP_MAP.get(targetGroupId);

        // 1. 合并其他匹配分组的词汇和来源ID
        for (int i = 1; i < matchedGroupIds.size(); i++) {
            String mergeGroupId = matchedGroupIds.get(i);
            MergeGroup mergeGroup = GROUP_MAP.get(mergeGroupId);

            // 合并词汇
            targetGroup.allWords.addAll(mergeGroup.allWords);
            // 合并来源ID（核心：汇总所有参与合并的原始ID）
            targetGroup.mergedSourceIds.addAll(mergeGroup.mergedSourceIds);
            // 删除被合并的分组（释放内存）
            GROUP_MAP.remove(mergeGroupId);
        }

        // 2. 加入当前DTO的词汇和来源ID
        targetGroup.allWords.addAll(cleanWords);
        targetGroup.mergedSourceIds.add(dto.getId()); // 新增当前DTO为来源
    }

    /**
     * 深拷贝DTO，避免原对象引用导致的字段篡改
     */
    private static SynonymDictDTO copyDto(SynonymDictDTO source) {
        SynonymDictDTO target = new SynonymDictDTO();
        target.setId(source.getId());
        target.setDeleted(source.getDeleted());
        target.setMergedSourceIds(new HashSet<>()); // 初始化来源ID集合
        // 深拷贝words（避免Set引用共享）
        if (source.getWords() != null) {
            target.setWords(new HashSet<>(source.getWords()));
        } else {
            target.setWords(new HashSet<>());
        }
        return target;
    }

    /**
     * 将分组转换为最终的DTO列表（赋值来源ID）
     */
    private static List<SynonymDictDTO> convertGroupsToDto() {
        List<SynonymDictDTO> result = new ArrayList<>();
        for (MergeGroup group : GROUP_MAP.values()) {
            SynonymDictDTO finalDto = copyDto(group.baseDto);
            // 设置合并后去重的words
            finalDto.setWords(new HashSet<>(group.allWords));
            // 核心：赋值合并来源ID（标记当前数据由哪些原始ID合并而来）
            finalDto.setMergedSourceIds(new HashSet<>(group.mergedSourceIds));
            result.add(finalDto);
        }
        return result;
    }
}
