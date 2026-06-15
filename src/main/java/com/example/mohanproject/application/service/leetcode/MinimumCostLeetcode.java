package com.example.mohanproject.application.service.leetcode;

import java.util.ArrayList;
import java.util.List;

/**
 * 使数组成为等数数组的最小代价
 * 给你一个长度为 n 下标从 0 开始的整数数组 nums 。
 * 你可以对 nums 执行特殊操作 任意次 （也可以 0 次）。每一次特殊操作中，你需要 按顺序 执行以下步骤：
 * 从范围 [0, n - 1] 里选择一个下标 i 和一个 正 整数 x 。
 * 将 |nums[i] - x| 添加到总代价里。
 * 将 nums[i] 变为 x 。
 * 如果一个正整数正着读和反着读都相同，那么我们称这个数是 回文数 。比方说，121 ，2552 和 65756 都是回文数，但是 24 ，46 ，235 都不是回文数。
 * 如果一个数组中的所有元素都等于一个整数 y ，且 y 是一个小于 109 的 回文数 ，那么我们称这个数组是一个 等数数组 。
 * 请你返回一个整数，表示执行任意次特殊操作后使 nums 成为 等数数组 的 最小 总代价。
 * 示例 1：
 * 输入：nums = [1,2,3,4,5]
 * 输出：6
 * 解释：我们可以将数组中所有元素变为回文数 3 得到等数数组，数组变成 [3,3,3,3,3] 需要执行 4 次特殊操作，代价为 |1 - 3| + |2 - 3| + |4 - 3| + |5 - 3| = 6 。
 * 将所有元素变为其他回文数的总代价都大于 6 。
 *
 * 示例 2：
 * 输入：nums = [10,12,13,14,15]
 * 输出：11
 * 解释：我们可以将数组中所有元素变为回文数 11 得到等数数组，数组变成 [11,11,11,11,11] 需要执行 5 次特殊操作，代价为 |10 - 11| + |12 - 11| + |13 - 11| + |14 - 11| + |15 - 11| = 11 。
 * 将所有元素变为其他回文数的总代价都大于 11 。
 *
 * 示例 3 ：
 * 输入：nums = [22,33,22,33,22]
 * 输出：22
 * 解释：我们可以将数组中所有元素变为回文数 22 得到等数数组，数组变为 [22,22,22,22,22] 需要执行 2 次特殊操作，代价为 |33 - 22| + |33 - 22| = 22 。
 * 将所有元素变为其他回文数的总代价都大于 22 。
 *
 * 提示：
 * 1 <= n <= 105
 * 1 <= nums[i] <= 109
 */
public class MinimumCostLeetcode {

    public static void main(String[] args) {
        int[] nums = {10,12,13,14,15};
        System.out.println(minimumCost(nums));
    }

    public static long minimumCost(int[] nums) {
        int max = nums[0];
        int min = nums[0];
        for (int i = 0 ; i < nums.length; i++){
            int temp = nums[i];
            min = Math.min(min, temp);
            max = Math.max(max, temp);
        }
        List<Integer> reverseList = new ArrayList<>();
        for (int i = min; i <= max ; i++){
            if (isPalindrome(i)){
                reverseList.add(i);
            }
        }

        long res;
        int base = reverseList.get(0);
        int temp = 0;
        for (int j = 0 ; j < nums.length ; j++){
            temp += Math.abs(nums[j] - base);
        }
        res = temp;


        for (int i = 1 ; i < reverseList.size(); i ++){
            base = reverseList.get(i);
            temp = 0;
            for (int j = 0 ; j < nums.length ; j++){
                temp += Math.abs(nums[j] - base);
            }
            res = Math.min(temp, res);
        }
        return res;
    }

    /**
     * 判断整数是否为回文数（字符串解法）
     * @param x 待判断的整数
     * @return 是否为回文数
     */
    public static boolean isPalindrome(int x) {
        // 转为字符串，直接对比正序和逆序
        String s = String.valueOf(x);
        // 双指针法对比首尾字符（也可直接用 new StringBuilder(s).reverse().toString().equals(s)）
        int left = 0;
        int right = s.length() - 1;
        while (left < right) {
            if (s.charAt(left) != s.charAt(right)) {
                return false;
            }
            left++;
            right--;
        }
        return true;
    }
}
