package com.xhj;

import com.xhj.RBTree.RBTree;
import org.junit.Test;

import java.util.Random;

/**
 * RBTreeTest
 *
 * @author XJks
 * @description 测试红黑树
 */

public class RBTreeTest {
    @Test
    public void test1() {
        RBTree<Integer, String> tree = new RBTree<>();
        for (int i = 1; i <= 100; i++) {
            tree.put(i, "Value" + i);
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            tree.visualize();
        }
        for (int i = 1; i <= 100; i++) {
            tree.remove(i);
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            tree.visualize();
        }
    }

    @Test
    public void test2() {
        RBTree<Integer, String> tree = new RBTree<>();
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
            if(choice == 0) {
                int key;
                do {
                    key = random.nextInt(100);
                }while (putSt[key]);
                tree.put(key, "Value" + key);
                putSt[key] = true;
                putCount++;
            } else {// 删除
                if(putCount == removeCount){
                    continue;
                }
                int key;
                do {
                    key = random.nextInt(100);
                }while (!putSt[key] || removeSt[key]);
                tree.remove(key);
                removeSt[key] = true;
                removeCount++;

            }

            tree.visualize();
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
        }
    }



}
