package com.xhj;

import com.alibaba.fastjson2.JSON;
import com.xhj.BPlusTree.BPlusTree;
import org.junit.Test;

import java.util.*;

/**
 * BTreeTest
 *
 * @author XJks
 * @description 测试B树
 */
public class BPlusTreeTest {
    @Test
    public void testPut() {
        BPlusTree<Integer, String> tree = new BPlusTree<>(2);
        for (int i = 1; i < 50; i++) {
            tree.put(i, "value" + i);
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            tree.visualize();
        }
    }

    @Test
    public void testPut1() {
        BPlusTree<Integer, String> tree = new BPlusTree<>(2);
        for (int i = 1; i < 29; i++) {
            tree.put(i, "value" + i);
//            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
//            tree.visualize();
        }

        tree.sequentialScan();
        tree.visualize();
    }

    @Test
    public void testRemove1() {
        BPlusTree<Integer, String> tree = new BPlusTree<>(2);
        for (int i = 1; i < 10; i++) {
            tree.put(i, "value" + i);
        }
        tree.visualize();

        for (int i = 1; i < 10; i++) {
            tree.remove(i);
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            tree.visualize();
        }
    }


    @Test
    public void testRandomPut1() {
        BPlusTree<Integer, String> tree = new BPlusTree<>();
        // 随机插入
        Random random = new Random();
        // 生成一段没有重复的随机数序列，保存在List中
        List<Integer> list = new ArrayList<>();
        while (list.size() < 35) {
            int key = random.nextInt(100);
            if (!list.contains(key)) {
                list.add(key);
            }
        }
        System.out.println(list);
        System.out.println("\n\n\n\n");
        for (int i = 0; i < list.size(); i++) {
            tree.put(list.get(i), "value" + list.get(i));
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            tree.visualize();
        }
    }

    @Test
    public void testRandomPut2() {
        BPlusTree<Integer, String> tree = new BPlusTree<>();
        // 生成一段没有重复的随机数序列，保存在List中
        String jsonStr = "[34, 89, 71, 70, 53, 64, 82, 46, 86, 43, 35, 95, 74, 26, 97, 90, 99, 77, 87, 75, 8, 83, 47, 81, 5, 22, 31, 56, 59, 7, 37, 61, 93, 58, 66]";
        List<Integer> list = JSON.parseArray(jsonStr, Integer.class);
        for (int i = 0; i < list.size(); i++) {
            tree.put(list.get(i), "value" + list.get(i));
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            tree.visualize();
        }
        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
        tree.sequentialScan();
    }

    @Test
    public void testPutAndRemove() {
        BPlusTree<Integer, String> tree = new BPlusTree<>(3);
        // 随机插入后删除
        Random random = new Random();
        boolean putSt[] = new boolean[101];
        boolean removeSt[] = new boolean[101];
        int putCount = 0, removeCount = 0;
        for (int i = 1; i <= 100; i++) {
            putSt[i] = false;
            removeSt[i] = false;
        }
        while (putCount < 100 || removeCount < 100) {
            int choice = random.nextInt(2);

            // 添加
            if (choice == 0) {
                int key;
                do {
                    key = random.nextInt(100);
                } while (putSt[key]);
                tree.put(key, "Value" + key);
                putSt[key] = true;
                putCount++;
            } else {// 删除
                if (putCount == removeCount) {
                    continue;
                }
                int key;
                do {
                    key = random.nextInt(100);
                } while (!putSt[key] || removeSt[key]);
                tree.remove(key);
                removeSt[key] = true;
                removeCount++;

            }

            tree.visualize();
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
        }
    }

    public static void main(String[] args) {
        // https://www.luogu.com.cn/problem/P3879
        Scanner scanner = new Scanner(System.in);
        BPlusTree<String, Set<Integer>> m = new BPlusTree<>();

        int n = scanner.nextInt();
        for (int i = 1; i <= n; ++i) {
            int l = scanner.nextInt();
            for (int j = 0; j < l; ++j) {
                String s = scanner.next();
                Set<Integer> search = m.search(s);
                if (search == null) {
                    TreeSet<Integer> objects = new TreeSet<>();
                    objects.add(i);
                    m.put(s, objects);
                } else {
                    search.add(i);
                }
            }
        }
        int p = scanner.nextInt();
        while (p-- > 0) {
            String s = scanner.next();
            if (m.search(s) != null) {
                for (int num : m.search(s)) {
                    System.out.print(num + " ");
                }
            }
            System.out.println();
        }
    }

    @Test
    public void testWithCompareMap() {
        Map<Integer, Integer> mp = new HashMap<>();
        BPlusTree<Integer, Integer> mp1 = new BPlusTree<>(6);
        Map<Integer, Integer> mp_ = new HashMap<>();
        Random random = new Random();
        random.setSeed(1000);
        final int N = 100000 + 10;
        for (int i = 0; i < N - 100; i++) {
            // 生成0到N-1的随机数
            int x = random.nextInt(N);
            mp.put(x, x);
            mp1.put(x, x);

            System.out.println(x);

            if (i % 3 == 0) {
                System.out.println("remove x: " + x);
                mp.remove(x);
                mp1.remove(x);
                mp_.remove(x);
            }

            // 生成0到N-1的随机数
            int y = random.nextInt(N);

            Integer my = mp1.search(y);
            Integer he = mp.get(y);
            if ((my == null && he != null) || (my != null && !my.equals(he))) {
                System.out.println("find fail " + my + " : " + y + " : " + he);
                return;
            }
        }
        System.out.println("test success!");
    }
}
