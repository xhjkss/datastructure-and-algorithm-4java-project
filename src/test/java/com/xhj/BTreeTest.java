package com.xhj;

import com.xhj.BTree.BTree;
import com.xhj.RBTree.RBTree;
import org.junit.Test;

import java.util.Random;

/**
 * BTreeTest
 *
 * @author XJks
 * @description 测试B树
 */
public class BTreeTest {
    @Test
    public void testPut() {
        BTree bTree = new BTree(3);
        for (int i = 1; i < 50; i++) {
            bTree.put(i, "value" + i);
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            bTree.visualize();
        }
    }

    @Test
    public void testRemove() {
        BTree bTree = new BTree(3);
        for (int i = 1; i <= 30; i++) {
            bTree.put(i, "value" + i);
        }
//        bTree.visualize();
//        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");



        for (int i = 1; i <= 30; i++) {
            bTree.remove(i);
            bTree.visualize();
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
        }
    }

    @Test
    public void testPutAndRemove(){
        BTree<Integer, String> tree = new BTree<>();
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

    @Test
    public void test3(){
        BTree tree = new BTree();
        tree.put(25,"1");
        tree.put(33,"2");
        tree.put(54,"3");
        tree.put(58,"3");
        tree.put(90,"3");
        tree.put(94,"3");
        tree.visualize();
        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");

        tree.remove(33);
        tree.visualize();
    }

    @Test
    public void test4(){
        BTree tree = new BTree();
        tree.put(0,"1");
        tree.put(13,"2");
        tree.put(18,"3");
        tree.put(19,"3");
        tree.put(36,"3");
        tree.put(38,"3");
        tree.put(41,"3");
        tree.put(47,"3");
        tree.put(80,"3");
        tree.put(83,"3");

        tree.visualize();
        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");

        tree.remove(0);
        tree.visualize();
    }
}
