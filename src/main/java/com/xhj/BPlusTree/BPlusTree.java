package com.xhj.BPlusTree;


import com.xhj.BTree.BTree;

import java.lang.reflect.Array;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * BTree
 *
 * @param <K> - 键类型
 * @param <V> - 值类型
 * @author XJks
 * @description B+树
 */
@SuppressWarnings("all")
public class BPlusTree<K extends Comparable, V> {
    /**
     * 自定义异常
     */
    static private class BPlusTreeException extends RuntimeException {
        public BPlusTreeException(String message) {
            super(message);
        }
    }

    /**
     * 在B+树结点中搜索给定键值的返回结果。
     * <p/>
     * 该结果有两部分组成。第一部分表示此次查找是否成功，
     * 如果查找成功，第二部分表示给定键值在B+树结点中的位置，
     * 如果查找失败，第二部分表示给定键值应该插入的位置。
     */
    private static class SearchResult {
        private boolean exist;
        private int index;

        public SearchResult(boolean exist, int index) {
            this.exist = exist;
            this.index = index;
        }

        public boolean isExist() {
            return exist;
        }

        public int getIndex() {
            return index;
        }
    }

    /**
     * B+树中的抽象结点，主要有分支结点和叶结点两种实现
     */
    private abstract static class Node<K extends Comparable, V> {
        /**
         * 非根结点中最大的键值数
         */
        protected int maxKeySize;
        /**
         * 结点的关键字数组，按键非降序存放，下标从1开始
         */
        protected Object[] keys;
        /**
         * 即key的数量
         */
        protected int keySize = 0;
        /**
         * 父结点
         */
        protected Node parent = null;

        /**
         * 结点最小度数 t >= 2
         * <p>
         * 非根结点中最小的键值数 minKeySize = t - 1
         * <p>
         * 非根结点中最大的键值数 maxKeySize = 2 * t - 1
         */
        public Node(int t) {
            this.keySize = 0;
            this.parent = null;
            this.maxKeySize = 2 * t - 1;
            // 关键字下标从1开始，这里还预留一个位置用来处理关键字溢出情况
            // 这里还预留一个位置用来处理关键字溢出情况
            this.keys = new Object[2 * t + 1 + 1];
        }

        /**
         * 返回关键字个数。
         * 如果是非叶子结点，根据B+树的定义，该结点的子结点个数为({@link #size()} + 1)。
         *
         * @return 关键字的个数
         */
        public int size() {
            return keySize;
        }

        /**
         * 获取父结点
         *
         * @return
         */
        public Node getParent() {
            return parent;
        }

        /**
         * 设置父结点
         *
         * @return
         */
        public void setParent(Node<K, V> parent) {
            this.parent = parent;
        }

        /**
         * 得到结点中给定索引的关键字。
         *
         * @param index - 给定的索引
         * @return 结点中给定索引的关键字
         */
        public K keyAt(int index) {
            return (K) keys[index];
        }

        /**
         * 直接设置结点中给定索引位置的key，TODO:不考虑自动调整keys的顺序问题
         *
         * @param key
         * @param index
         */
        public void setKey(K key, int index) {
            keys[index] = key;
        }

        /**
         * 在该结点中插入给定的关键字，
         * 该方法保证插入之后，其键值还是以非降序存放。
         * <p/>
         * 不过该方法的时间复杂度为O(t)。
         * <p/>
         * <b>注意：</b>B+树中不允许键值重复。
         *
         * @param key - 给定的键
         * @return true，如果插入成功，false，如果插入失败
         */
        public void insertKey(K key) {
            SearchResult result = searchKey(key);
            if (result.isExist()) {
                // 如果存在，则直接返回
                return;
            } else {
                // 如果不存在，直接插入，返回null
                insertKey(key, result.getIndex());
            }
        }

        /**
         * 在该结点中给定索引的位置插入给定的项，自动调整keys的大小，TODO：如果是分支结点,则需要重写该方法，调整对应子结点chilren
         *
         * @param key   - 给定的键
         * @param index - 给定的索引
         */
        public void insertKey(K key, int index) {
            // 将keys右移，为插入的元素腾出位置，并调整children
            for (int i = keySize; i >= index; --i) {
                keys[i + 1] = keys[i];
            }
            keys[index] = key;
            keySize++;
        }

        /**
         * 将给定的项追加到结点的末尾，TODO:如果是分支结点，则不会自动调整children的位置，主要用于两个结点之间的key转移，新增结点的添加key
         *
         * @param key - 给定的键
         */
        public void addKey(K key) {
            keys[++keySize] = key;
        }

        /**
         * 在结点中查找给定的键。
         * 如果结点中存在给定的键，则返回一个<code>SearchResult</code>，
         * 标识此次查找成功，给定的键在结点中的索引和给定的键关联的值；
         * 如果不存在，则返回<code>SearchResult</code>，
         * 标识此次查找失败，给定的键应该插入的位置，该键的关联值为null。
         * <p/>
         * 如果查找失败，返回结果中的索引域为[0, {@link #size()}]；
         * 如果查找成功，返回结果中的索引域为[0, {@link #size()} - 1]
         * <p/>
         * 这是一个二分查找算法，可以保证时间复杂度为O(log(t))。
         *
         * @param key - 给定的键值
         * @return - 查找结果，TODO:查找到的位置是keys[index] >= key
         */
        public SearchResult searchKey(K key) {
            int low = 1;
            int high = keySize;
            int mid = 1;
            while (low <= high) {
                mid = (low + high) / 2; // 下取整，BTree实现中，l+h不可能溢出
                K keyTemp = (K) keys[mid];
                if (keyTemp.compareTo(key) == 0) // keyTemp == key
                    break;
                else if (keyTemp.compareTo(key) > 0) // keyTemp > key
                    high = mid - 1;
                else // keyTemp < key
                    low = mid + 1;
            }
            boolean result = false;
            int index = 1;
            if (low <= high) // 说明查找成功
            {
                result = true;
                index = mid; // index表示元素所在的位置
            } else {
                /**
                 * TODO:根据low的限定范围进行简单解释：
                 *          因为在循环中keys[low] < keys[high] > key
                 *          low希望寻找到keys[low] >= key的边界,high希望寻找到keys[high] <= key的边界
                 *          循环结束时，low > high，low与high交叉，若keys中没有对应key的元素，则keys[low] > key，不会有==的情况，则将新元素插入到该位置，让index以后的老元素右移
                 */
                result = false;
                index = low;
            }
            return new SearchResult(result, index);
        }

        /**
         * 在当前结点中插入给定的项。
         *
         * @param key
         * @param value
         * @return
         */
        abstract V insert(K key, V value);

        /**
         * 从当前结点或其子树获取对应的key的value
         *
         * @param key
         * @return
         */
        abstract V get(K key);

        /**
         * 删除当前结点或其子树中对应的key的项
         *
         * @param key
         * @return
         */
        abstract V remove(K key);
    }

    /**
     * 分支结点
     *
     * @param <K>
     * @param <V>
     */
    private static class BranchNode<K extends Comparable, V> extends Node<K, V> {
        /**
         * TODO:注意!!!
         *     1.在《数据结构（C语言版 第2版） (严蔚敏)》中定义的B+树，分支结点孩子数量与关键字数量相同
         *     2.在查阅其他资料后，有些资料中定义的B+树，分支结点孩子数量与关键字数量相差1，即 分支结点孩子数量 = 关键字数量 + 1，比如数据可视化网站https://www.cs.usfca.edu/~galles/visualization/BPlusTree.html采用了这种方法
         *     总之，本代码对B+树的实现参考数据可视化网站https://www.cs.usfca.edu/~galles/visualization/BPlusTree.html，而不是《数据结构（C语言版 第2版） (严蔚敏)》
         * <p>
         * TODO:
         *  分支结点的关键字数量与子结点数量相差1，即 分支结点孩子数量 = 关键字数量 + 1
         *  分支结点孩子下标从0开始，关键字下标从1开始
         *  分支结点的关键字数量范围为[minKeySize, maxKeySize]
         * <p>
         * TODO:
         *  分支结点关键字与其左右子结点的大小关系：
         *  对应下标为i(i >= 1)的关键字key[i]，其左子结点的下标为i - 1，右子结点的下标为i
         *  左子节点的关键字都小于key[i]，右子节点的关键字都大于等于key[i]
         *  leftChild = children[i - 1],rightChild = children[i]
         *  即leftChild.keys[leftChild.keySize] < key[i] <= rightChild.keys[1]
         */
        private Node<K, V>[] children;

        public BranchNode(int t) {
            super(t);
            // 这里预留一个位置用来处理关键字溢出情况
            this.children = new Node[2 * t + 1 + 1];
        }

        /**
         * 直接设置结点中给定索引位置的child，TODO:不考虑自动调整keys与children的顺序问题
         *
         * @param child
         * @param index
         */
        public void setChild(Node<K, V> child, int index) {
            // 设置父亲结点
            if (child != null)
                child.setParent(this);
            children[index] = child;
        }

        /**
         * 返回结点中给定索引的子结点。
         * <p/>
         * 你需要自己保证给定的索引是合法的。
         *
         * @param index - 给定的索引
         * @return 给定索引对应的子结点
         */
        public Node<K, V> childAt(int index) {
            return children[index];
        }

        /**
         * 在该结点中给定索引的位置插入给定的项，自动调整keys的大小，TODO：如果是分支结点,则需要重写该方法，调整对应子结点chilren
         *
         * @param key   - 给定的键
         * @param index - 给定的索引
         */
        @Override
        public void insertKey(K key, int index) {
            // 将keys右移，为插入的元素腾出位置，并调整children
            for (int i = keySize; i >= index; --i) {
                keys[i + 1] = keys[i];
            }
            // 设置children的索引，子结点的索引从0开始，keys的索引从1开始，子结点的索引比keys多一个
            for (int i = keySize; i >= index - 1; --i) {
                children[i + 1] = children[i];
            }
            keys[index] = key;
            keySize++;
        }


        /**
         * @param key
         * @param value
         * @return
         */
        @Override
        public V insert(K key, V value) {
            SearchResult result = searchKey(key);
            // 如果分支结点中存在相等的关键字，则从所查找关键字的右侧继续插入
            if (result.isExist()) {
                return children[result.getIndex()].insert(key, value);
            } else {
                // 如果分支结点中不存在相等的关键字，则从所查找关键字的左侧继续插入
                return children[result.getIndex() - 1].insert(key, value);
            }
        }

        @Override
        V get(K key) {
            SearchResult result = searchKey(key);
            // 如果分支结点中存在相等的关键字，则从所查找关键字的右侧继续查询
            if (result.isExist()) {
                return children[result.getIndex()].get(key);
            } else {
                // 如果分支结点中不存在相等的关键字，则从所查找关键字的左侧继续查询
                return children[result.getIndex() - 1].get(key);
            }
        }

        @Override
        V remove(K key) {
            SearchResult result = searchKey(key);
            // 如果分支结点中存在相等的关键字，则从所查找关键字的右侧继续删除
            if (result.isExist()) {
                return children[result.getIndex()].remove(key);
            } else {
                // 如果分支结点中不存在相等的关键字，则从所查找关键字的左侧继续删除
                return children[result.getIndex() - 1].remove(key);
            }
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("BranchNode{");
            for (int i = 1; i <= maxKeySize + 1; i++) {
                if (keys[i] != null) {
                    sb.append(i + ":" + keys[i]);
                } else {
                    sb.append(i + ":" + "null");
                }
                if (i < maxKeySize + 1) {
                    sb.append(", ");
                }
            }
            sb.append("}");
            return sb.toString();
        }
    }

    /**
     * 分支结点
     *
     * @param <K>
     * @param <V>
     */
    private static class LeafNode<K extends Comparable, V> extends Node<K, V> {
        /**
         * TODO:注意!!!
         *     1.在《数据结构（C语言版 第2版） (严蔚敏)》中定义的B+树，分支结点孩子数量与关键字数量相同
         *     2.在查阅其他资料后，有些资料中定义的B+树，分支结点孩子数量与关键字数量相差1，即 分支结点孩子数量 = 关键字数量 + 1，比如数据可视化网站https://www.cs.usfca.edu/~galles/visualization/BPlusTree.html采用了这种方法
         *     总之，本代码对B+树的实现参考数据可视化网站https://www.cs.usfca.edu/~galles/visualization/BPlusTree.html，而不是《数据结构（C语言版 第2版） (严蔚敏)》
         * <p>
         * TODO:
         *  分支结点的关键字数量与子结点数量相差1，即 分支结点孩子数量 = 关键字数量 + 1
         *  分支结点孩子下标从0开始，关键字下标从1开始
         *  分支结点的关键字数量范围为[minKeySize, maxKeySize]
         * <p>
         * TODO:
         *  分支结点关键字与其左右子结点的大小关系：
         *  对应下标为i(i >= 1)的关键字key[i]，其左子结点的下标为i - 1，右子结点的下标为i
         *  左子节点的关键字都小于key[i]，右子节点的关键字都大于等于key[i]
         *  leftChild = children[i - 1],rightChild = children[i]
         *  即leftChild.keys[leftChild.keySize] < key[i] <= rightChild.keys[1]
         */
        private Object[] values;

        /**
         * 叶子结点的前一个兄弟结点
         */
        private LeafNode preNode;

        /**
         * 叶子结点的下一个兄弟结点
         */
        private LeafNode nextNode;

        public LeafNode(int t) {
            super(t);
            // 这里预留一个位置用来处理关键字溢出情况
            this.values = new Object[2 * t + 1];
            preNode = null;
            nextNode = null;
        }

        /**
         * 设置叶子结点的前一个结点
         *
         * @param preNode
         */
        public void setPreNode(LeafNode<K, V> preNode) {
            this.preNode = preNode;
        }

        public LeafNode<K, V> getPreNode() {
            return preNode;
        }

        /**
         * 设置叶子结点的后一个结点
         *
         * @param nextNode
         */
        public void setNextNode(LeafNode<K, V> nextNode) {
            this.nextNode = nextNode;
        }

        public LeafNode<K, V> getNextNode() {
            return nextNode;
        }

        /**
         * @param key
         * @param value
         * @return
         */
        @Override
        public V insert(K key, V value) {
            SearchResult result = searchKey(key);
            // 如果叶子结点中存在相等的关键字，则更新值
            if (result.isExist()) {
                V oldValue = (V) values[result.getIndex()];
                values[result.getIndex()] = value;
                return oldValue;
            } else {
                // 如果叶子结点中不存在相等的关键字，则右移相关关键字进行插入
                insert(key, value, result.getIndex());
                return null;
            }
        }

        /**
         * 在叶子结点中给定索引的位置插入给定的项，自动调整keySize和values
         *
         * @param key
         * @param value
         * @param index
         */
        private void insert(K key, V value, int index) {
            // 将keys和values右移，为插入的元素腾出位置
            for (int i = keySize; i >= index; --i) {
                keys[i + 1] = keys[i];
                values[i + 1] = values[i];
            }
            keys[index] = key;
            values[index] = value;
            keySize++;
        }

        @Override
        V get(K key) {
            SearchResult result = searchKey(key);
            // 如果叶子结点中存在相等的关键字，则返回对应值
            if (result.isExist()) {
                return (V) values[result.getIndex()];
            } else {
                // 如果叶子结点中不存在相等的关键字，则返回null
                return null;
            }
        }

        @Override
        V remove(K key) {
            SearchResult result = searchKey(key);
            // 如果叶子结点中存在相等的关键字，则删除该值
            if (result.isExist()) {
                return remove(result.getIndex());
            } else {
                // 如果叶子结点中不存在相等的关键字，则返回null
                return null;
            }
        }

        /**
         * 删除给定的values，自动调整keys,values的位置关系
         *
         * @param index - 给定的索引
         */
        public V remove(int index) {
            V oldValue = (V) values[index];
            // 该结点内部keys和values左移
            for (int i = index; i < keySize; ++i) {
                keys[i] = keys[i + 1];
                values[i] = values[i + 1];
            }
            // 删除最后一个key和value
            keys[keySize] = null;
            values[keySize] = null;
            // 调整关键字数量
            keySize--;
            return oldValue;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("LeafNode{");
            for (int i = 1; i <= maxKeySize + 1; i++) {
                if (keys[i] != null) {
                    sb.append(i + ":" + keys[i]);
                } else {
                    sb.append(i + ":" + "null");
                }
                if (i < maxKeySize + 1) {
                    sb.append(", ");
                }
            }
            sb.append("}");
            return sb.toString();
        }
    }

    // 默认的B+树的最小度数DEFAULT_T,参考算法导论中对B树的定义
    private static final int DEFAULT_T = 2;

    /**
     * 根据算法导论第3版定义B+树，t是B+树的最小度数，且t >= 2
     * 根据B+树的定义，B+树的每个非根结点的关键字数n满足(t - 1) <= n <= (2t - 1)
     */
    private int t = DEFAULT_T;

    /**
     * 非根结点中最小的键值数
     */
    private int minKeySize = t - 1;

    /**
     * 非根结点中最大的键值数
     */
    private int maxKeySize = 2 * t - 1;

    /**
     * B+树的根结点
     */
    private Node<K, V> root;

    /**
     * 构造一颗B+树，键值采用采用自然排序方式
     */
    public BPlusTree() {
    }

    public BPlusTree(int t) {
        this();
        this.t = t;
        minKeySize = t - 1;
        maxKeySize = 2 * t - 1;
    }

    /**
     * 搜索给定的键。
     *
     * @param key - 给定的键值
     * @return 键关联的值，如果存在，否则null
     */
    public V search(K key) {
        if (root == null) {
            throw new BPlusTreeException("B+树为空");
        }
        return search(root, key);
    }

    /**
     * 在以给定结点为根的子树中，递归搜索
     * 给定的<code>key</code>
     *
     * @param node - 子树的根结点
     * @param key  - 给定的键值
     * @return 键关联的值，如果存在，否则null
     */
    private V search(Node<K, V> node, K key) {
        // 因为可能查找不到对应的key，所以这里返回null
        if (node == null) return null;
        SearchResult result = node.searchKey(key);
        if (node instanceof BranchNode) {
            // 如果分支结点中存在相等的关键字，则从所查找关键字的右侧继续查询
            if (result.isExist()) {
                return ((BranchNode<K, V>) node).children[result.getIndex()].get(key);
            } else {
                // 如果分支结点中不存在相等的关键字，则从所查找关键字的左侧继续查询
                return ((BranchNode<K, V>) node).children[result.getIndex() - 1].get(key);
            }
        } else {
            // 如果是叶子结点，直接查询
            if (result.isExist()) {
                return ((LeafNode<K, V>) node).get(key);
            } else {
                return null;
            }
        }
    }

    /**
     * 顺序扫描B+树的底层叶子结点
     */
    public void sequentialScan() {
        Node<K, V> node = root;
        // 先找到最底层的叶子结点
        while (node instanceof BranchNode) {
            node = ((BranchNode<K, V>) node).childAt(0);
        }
        // 顺序扫描叶子结点
        LeafNode <K, V> leafNode = (LeafNode<K, V>) node;
        while (leafNode != null) {
            System.out.println(leafNode);
            System.out.println("--->");
            leafNode = leafNode.getNextNode();
        }
    }

    /**
     * 分裂一个溢出子结点<code>childNode</code>。
     */
    private void splitNodeIfNecessary(Node<K, V> currentNode) {
        // 如果当前结点的keys数量小于等于maxKeySize，则不需要分裂
        if (currentNode.size() <= maxKeySize) return;
        // 获取当前结点的父结点
        Node<K, V> parentNode = currentNode.getParent();
        // 如果当前结点是根结点，则创建一个新的根结点
        if (parentNode == null) {
            parentNode = new BranchNode<>(t);
            root = parentNode;
            // 处理分支结点
            if (currentNode instanceof BranchNode) {
                // 创建分裂后的新结点-作为当前结点的右兄弟
                BranchNode<K, V> rightSiblingNode = new BranchNode<K, V>(t);

                // 提取溢出子结点的中间项，key其索引为t + 1，使其上移成为父结点的项，TODO:注意!!!如果是分支结点，则需要删除midKey。如果是叶子结点需要将midKey移动到rightSiblingNode，保持我们设置的节点间关键字大小顺序
                K midKey = currentNode.keyAt(t + 1);
                currentNode.setKey(null, t + 1);

                // 将溢出子结点中索引(索引从1开始，范围为1到2t)为[t + 1 + 1, 2t]的t项插入新的结点中
                for (int i = t + 1 + 1; i <= maxKeySize + 1; ++i) {
                    rightSiblingNode.setKey(currentNode.keyAt(i), i - (t + 1));
                    currentNode.setKey(null, i);
                }

                // 处理其子结点
                for (int i = t + 1; i <= maxKeySize + 1; ++i) {
                    // 将溢出子结点中索引(索引从0开始，范围为0到2t + 1)为[t, 2t + 1]的t + 1个子结点插入新的结点中
                    rightSiblingNode.setChild(((BranchNode<K, V>) currentNode).childAt(i), i - (t + 1));
                    // 删除溢出子结点中索引为[t, 2t + 1]的t + 1个子结点
                    ((BranchNode<K, V>) currentNode).setChild(null, i);
                }

                // 改变溢出子结点的keySize
                currentNode.keySize = t;
                // 改变新结点的keySize
                rightSiblingNode.keySize = t - 1;

                // 将key插入父结点
                parentNode.setKey(midKey, 1);
                // TODO:建立父结点与当前结点的关系，需要先插入当前结点，再插入新结点
                ((BranchNode<K, V>) parentNode).setChild(currentNode, 0);
                // 将新结点插入父结点
                ((BranchNode<K, V>) parentNode).setChild(rightSiblingNode, 1);
                // 设置父结点的keySize
                parentNode.keySize = 1;
                return;
            } else {// 处理叶子结点
                // 创建分裂后的新结点-作为当前结点的右兄弟
                LeafNode<K, V> rightSiblingNode = new LeafNode<>(t);

                // 提取溢出子结点的中间项，key其索引为t + 1，使其上移成为父结点的项，TODO:注意!!!如果是分支结点，则需要删除midKey。如果是叶子结点需要将midKey移动到rightSiblingNode，保持我们设置的节点间关键字大小顺序
                K midKey = currentNode.keyAt(t + 1);

                // 将溢出子结点中索引(索引从1开始，范围为1到2t)为[t + 1, 2t]的t项插入新的结点中，包含midKey
                for (int i = t + 1; i <= maxKeySize + 1; ++i) {
                    rightSiblingNode.setKey(currentNode.keyAt(i), i - t);
                    currentNode.setKey(null, i);
                }

                // 改变溢出子结点的keySize
                currentNode.keySize = t;
                // 改变新结点的keySize
                rightSiblingNode.keySize = t;

                // 将key插入父结点
                parentNode.setKey(midKey, 1);
                // TODO:建立父结点与当前结点的关系，需要先插入当前结点，再插入新结点
                ((BranchNode<K, V>) parentNode).setChild(currentNode, 0);
                // 将新结点插入父结点
                ((BranchNode<K, V>) parentNode).setChild(rightSiblingNode, 1);
                // 设置父结点的keySize
                parentNode.keySize = 1;

                // 连接currentNode和rightSiblingNode
                ((LeafNode<K, V>) currentNode).setNextNode(rightSiblingNode);
                rightSiblingNode.setPreNode((LeafNode<K, V>) currentNode);
                return;
            }
        } else {
            // 处理分支结点
            if (currentNode instanceof BranchNode) {
                // TODO:获取当前结点在父结点中的索引，searchResult存储的索引是第一个大于等于key的索引，由于溢出结点的keys的下标范围为[1, 2t]，children的下标范围为[0, 2t]，children的下标范围比keys多一个，可画图思考，该searchResult.getIndex() - 1刚好是当前结点在父结点中在children中的索引
                SearchResult searchResult = parentNode.searchKey(currentNode.keyAt(1));
                int index = searchResult.getIndex() - 1;

                // 创建分裂后的新结点-作为当前结点的右兄弟
                BranchNode<K, V> rightSiblingNode = new BranchNode<>(t);

                // 提取溢出子结点的中间项，key其索引为t + 1，使其上移成为父结点的项，TODO:注意!!!如果是分支结点，则需要删除midKey。如果是叶子结点需要将midKey移动到rightSiblingNode，保持我们设置的节点间关键字大小顺序K midKey = currentNode.keyAt(t);
                K midKey = currentNode.keyAt(t + 1);
                currentNode.setKey(null, t + 1);

                // 将溢出子结点中索引(索引从1开始，范围为1到2t)为[t + 1, 2t]的t项插入新的结点中，包含midKey
                for (int i = t + 1 + 1; i <= maxKeySize + 1; ++i) {
                    rightSiblingNode.setKey(currentNode.keyAt(i), i - (t + 1));
                    currentNode.setKey(null, i);
                }

                // 处理其子结点
                for (int i = t + 1; i <= maxKeySize + 1; ++i) {
                    // 将溢出子结点中索引(索引从0开始，范围为0到2t + 1)为[t, 2t + 1]的t + 1个子结点插入新的结点中
                    rightSiblingNode.setChild(((BranchNode<K, V>) currentNode).childAt(i), i - (t + 1));
                    // 删除溢出子结点中索引为[t, 2t + 1]的t + 1个子结点
                    ((BranchNode<K, V>) currentNode).setChild(null, i);
                }


                // 改变溢出子结点的keySize
                currentNode.keySize = t;
                // 改变新结点的keySize
                rightSiblingNode.keySize = t - 1;

                // 将key插入父结点
                parentNode.insertKey(midKey);

                // 上移的midKey在父结点中的位置，需要查询才能知晓，因为midKey可能在之前就存在了
                SearchResult searchResultTemp = parentNode.searchKey(midKey);
                int midKeyIndex = searchResultTemp.getIndex();

                // 将新结点插入父结点
                ((BranchNode<K, V>) parentNode).setChild(rightSiblingNode, midKeyIndex);

                // 递归向上调整父结点
                splitNodeIfNecessary(parentNode);
            } else {// 处理叶子结点
                // TODO:获取当前结点在父结点中的索引，searchResult存储的索引是第一个大于等于key的索引，由于溢出结点的keys的下标范围为[1, 2t]，children的下标范围为[0, 2t]，children的下标范围比keys多一个，可画图思考，该searchResult.getIndex() - 1刚好是当前结点在父结点中在children中的索引
                // TODO:因为当前结点是叶子结点，其关键字可能在上层结点出现，则需要进一步查找
                int index;
                SearchResult searchResult = parentNode.searchKey(currentNode.keyAt(1));
                if (searchResult.isExist()) {
                    index = searchResult.getIndex();
                } else {
                    index = searchResult.getIndex() - 1;
                }

                // 创建分裂后的新结点-作为当前结点的右兄弟
                LeafNode<K, V> rightSiblingNode = new LeafNode<>(t);

                // 提取溢出子结点的中间项，key其索引为t + 1，使其上移成为父结点的项，TODO:注意!!!如果是分支结点，则需要删除midKey。如果是叶子结点需要将midKey移动到rightSiblingNode，保持我们设置的节点间关键字大小顺序K midKey = currentNode.keyAt(t);
                K midKey = currentNode.keyAt(t + 1);

                // 将溢出子结点中索引(索引从1开始，范围为1到2t)为[t + 1, 2t]的t项插入新的结点中，包含midKey
                for (int i = t + 1; i <= maxKeySize + 1; ++i) {
                    rightSiblingNode.setKey(currentNode.keyAt(i), i - t);
                    currentNode.setKey(null, i);
                }

                // 改变溢出子结点的keySize
                currentNode.keySize = t;
                // 改变新结点的keySize
                rightSiblingNode.keySize = t;

                // 将key插入父结点
                parentNode.insertKey(midKey);

                // 上移的midKey在父结点中的位置，需要查询才能知晓，因为midKey可能在之前就存在了
                SearchResult searchResultTemp = parentNode.searchKey(midKey);
                int midKeyIndex = searchResultTemp.getIndex();

                // 将新结点插入父结点
                ((BranchNode<K, V>) parentNode).setChild(rightSiblingNode, midKeyIndex);

                // 连接currentNode和rightSiblingNode
                ((LeafNode<K, V>) currentNode).setNextNode(rightSiblingNode);
                rightSiblingNode.setPreNode((LeafNode<K, V>) currentNode);

                // 递归向上调整父结点
                splitNodeIfNecessary(parentNode);
            }

        }
    }

    /**
     * 在一个结点中插入给定的项。
     *
     * @param node - 结点
     * @param key  - 给定的键
     * @param key  - 给定的值
     * @return 如果B+树中存在给定键关联的项，则返回删除的项，否则null
     */
    private V insert(Node<K, V> node, K key, V value) {
        assert node.size() <= maxKeySize;
        // 如果是叶子结点，直接插入
        if (node instanceof LeafNode) {
            V oldValue = node.insert(key, value);
            splitNodeIfNecessary(node);
            return oldValue;
        } else {
            //找到key在给定结点应该插入的位置，那么key应该插入该位置对应的子树中
            SearchResult result = node.searchKey(key);
            // 如果分支结点中存在相等的关键字，则从所查找关键字的右侧继续插入
            if (result.isExist()) {
                Node<K, V> childNode = ((BranchNode<K, V>) node).childAt(result.getIndex());
                return insert(childNode, key, value);
            } else {
                // 如果分支结点中存在相等的关键字，则从所查找关键字的左侧继续插入
                Node<K, V> childNode = ((BranchNode<K, V>) node).childAt(result.getIndex() - 1);
                return insert(childNode, key, value);
            }
        }
    }


    /**
     * 如果B+树中存在给定的键，则更新值。
     * 否则插入。
     *
     * @param key   - 键
     * @param value - 值
     * @return 如果B+树中存在给定的键，则返回之前的值，否则null
     */
    public V put(K key, V value) {
        // 如果B+树为空，则创建一个新的根结点
        if (root == null) {
            root = new LeafNode<>(t);
        }
        return insert(root, key, value);
    }


    public void visualize() {
        if (root == null) {
            System.out.println("B+树为空");
            return;
        }
        printHelper(root, "\t");
    }

    private static void printHelper(Node root, String start) {
        if (root == null) {
            return;
        }
        String mid = start.substring(0, start.lastIndexOf("\t")) + "└---";
        System.out.println(mid + root);
        if (root instanceof LeafNode) {
            return;
        }

        start = start + "\t";
        if (((BranchNode<?, ?>) root).children != null) {
            for (int i = 0; i <= root.keySize; i++) {
                printHelper(((BranchNode<?, ?>) root).children[i], start);
            }
        }
    }
}
