package com.example.mohanproject.application.service.leetcode;

import com.alibaba.fastjson.JSONObject;

/**
 * 仓库管理员以数组 stock 形式记录商品库存表，其中 stock[i] 表示对应商品库存余量。请返回库存余量最少的 cnt 个商品余量，返回 顺序不限。
 * 示例 1：
 * 输入：stock = [2,5,7,4], cnt = 1
 * 输出：[2]
 *
 * 示例 2：
 * 输入：stock = [0,2,3,6], cnt = 2
 * 输出：[0,2] 或 [2,0]
 */
public class InventoryManagementLeetcode {

    public static void main(String[] args) {
        int[] stock = {1,2,5,3,4,6,8};
        inventoryManagement(stock, 2);
    }

    public static int[] inventoryManagement(int[] stock, int cnt) {
        for (int i = 0; i < stock.length - 1; i++){
            for (int j = i + 1; j < stock.length; j++){
                if (stock[i] > stock[j]){
                    int temp = stock[i];
                    stock[i] = stock[j];
                    stock[j] = temp;
                }
            }
        }
        int[] res = new int[cnt];
        for (int i = 0; i < cnt ; i++){
            res[i] = stock[i];
        }
        return res;
    }
}
