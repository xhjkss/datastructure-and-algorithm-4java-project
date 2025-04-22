package com.xhj.BTree;


/**
 * BTree
 *
 * @param <K> - 键类型
 * @param <V> - 值类型
 * @author XJks
 * @description B树
 */
@SuppressWarnings("all")
public class BTree<K extends Comparable, V> {
    /**
     * 自定义异常
     */
    static private class BTreeException extends RuntimeException {
        public BTreeException(String message) {
            super(message);
        }
    }

    /**
     * B树结点中的键值对。
     * <p/>
     * B树的结点中存储的是键值对。
     * 通过键访问值。
     *
     * @param <K> - 键类型
     * @param <V> - 值类型
     */
    private static class Entry<K extends Comparable, V> {
        private K key;
        private V value;

        public Entry(K k, V v) {
            this.key = k;
            this.value = v;
        }

        public K getKey() {
            return key;
        }

        public V getValue() {
            return value;
        }

        public void setValue(V value) {
            this.value = value;
        }

        @Override
        public String toString() {
            return key + ":" + value;
        }
    }

    /**
     * 在B树结点中搜索给定键值的返回结果。
     * <p/>
     * 该结果有两部分组成。第一部分表示此次查找是否成功，
     * 如果查找成功，第二部分表示给定键值在B树结点中的位置，
     * 如果查找失败，第二部分表示给定键值应该插入的位置。
     */
    private static class SearchResult<V> {
        private boolean exist;
        private int index;
        private V value;

        public SearchResult(boolean exist, int index) {
            this.exist = exist;
            this.index = index;
        }

        public SearchResult(boolean exist, int index, V value) {
            this(exist, index);
            this.value = value;
        }

        public boolean isExist() {
            return exist;
        }

        public int getIndex() {
            return index;
        }

        public V getValue() {
            return value;
        }
    }

    /**
     * B树中的结点。
     */
    private static class BTreeNode<K extends Comparable, V> {
        /**
         * 即key的数量
         */
        private int entrySize = 0;
        /**
         * 非根结点中最大的键值数
         */
        private int maxKeySize;
        /**
         * 结点的项，按键非降序存放
         */
        private Entry<K, V>[] entrys;
        /**
         * 内结点的子结点
         */
        private BTreeNode<K, V>[] children;
        /**
         * 父结点
         */
        private BTreeNode parent = null;
        /**
         * 是否为叶子结点
         */
        private boolean leaf = true;

        /**
         * 结点最小度数 t >= 2
         * <p>
         * 非根结点中最小的键值数 minKeySize = t - 1
         * <p>
         * 非根结点中最大的键值数 maxKeySize = 2 * t - 1
         */
        private BTreeNode(int t) {
            /**
             * entrys下标从1开始，children下标从0开始，方便取对应entry的左右子结点
             * e.g 某一entry下标为index >= 1,则左子结点下标为index - 1，右子结点下标为index
             *
             * 可能存在的疑问，为啥entrys和children都额外预留了一个空间，这是为了应对插入溢出的情况
             */
            entrySize = 0;
            maxKeySize = 2 * t - 1;
            entrys = new Entry[2 * t + 1];
            children = new BTreeNode[2 * t + 1 + 1];
            leaf = false;
            parent = null;
        }

        public boolean isLeaf() {
            return leaf;
        }

        public void setLeaf(boolean leaf) {
            this.leaf = leaf;
        }

        public void setParent(BTreeNode parent) {
            this.parent = parent;
        }

        public BTreeNode getParent() {
            return parent;
        }

        /**
         * 返回项的个数。如果是非叶子结点，根据B树的定义，
         * 该结点的子结点个数为({@link #size()} + 1)。
         *
         * @return 关键字的个数
         */
        public int size() {
            return entrySize;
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
         * @return - 查找结果，TODO:查找到的位置是entrys[index].getKey() >= key
         */
        public SearchResult<V> searchKey(K key) {
            int low = 1;
            int high = entrySize;
            int mid = 1;
            while (low <= high) {
                mid = (low + high) / 2; // 下取整，BTree实现中，l+h不可能溢出
                Entry<K, V> entry = entrys[mid];
                if (entry.getKey().compareTo(key) == 0) // entrys.get(mid).getKey() == key
                    break;
                else if (entry.getKey().compareTo(key) > 0) // entrys.get(mid).getKey() > key
                    high = mid - 1;
                else // entry.get(mid).getKey() < key
                    low = mid + 1;
            }
            boolean result = false;
            int index = 1;
            V value = null;
            if (low <= high) // 说明查找成功
            {
                result = true;
                index = mid; // index表示元素所在的位置
                value = entrys[index].getValue();
            } else {
                /**
                 * TODO:根据low的限定范围进行简单解释：
                 *          因为在循环中entrys.get(low).getKey() < key，entrys.get(high).getKey() > key
                 *          low希望寻找到entrys.get(low).getKey() >= key的边界,high希望寻找到entrys.get(high).getKey() <= key的边界
                 *          循环结束时，low > high，low与high交叉，若entrys中没有对应key的元素，则entrys.get(low).getKey() > key，不会有==的情况，则将新元素插入到该位置，让index以后的老元素右移
                 */
                result = false;
                index = low;
            }
            return new SearchResult<V>(result, index, value);
        }

        /**
         * 得到结点中给定索引的项。
         *
         * @param index - 给定的索引
         * @return 结点中给定索引的项
         */
        public Entry<K, V> entryAt(int index) {
            return entrys[index];
        }

        /**
         * 如果结点中存在给定的键，则更新其关联的值。
         * 否则插入。
         *
         * @param entry - 给定的项
         * @return null，如果结点之前不存在给定的键，否则返回给定键之前关联的值
         */
        public V putEntry(Entry<K, V> entry) {
            SearchResult<V> result = searchKey(entry.getKey());
            if (result.isExist()) {
                V oldValue = entrys[result.getIndex()].getValue();
                entrys[result.getIndex()].setValue(entry.getValue());
                return oldValue;
            } else {
                insertEntry(entry, result.getIndex());
                return null;
            }
        }

        /**
         * 将给定的项追加到结点的末尾，TODO:不会自动调整children的位置，主要用于两个结点之间的entry转移，新增结点的添加entry
         *
         * @param entry - 给定的项
         */
        public void addEntry(Entry<K, V> entry) {
            entrys[++entrySize] = entry;
        }

        /**
         * 删除给定的entry，自动调整entrys,children的位置关系
         *
         * @param key
         * @return
         */
        public Entry<K, V> removeEntry(K key) {
            SearchResult<V> result = searchKey(key);
            // 如果key对应的entry存在，则删除对应entry
            if (result.isExist()) {
                return removeEntry(result.getIndex());
            }

            return null;
        }


        /**
         * 删除给定的entry，自动调整entrys,children的位置关系
         *
         * @param index - 给定的索引
         */
        public Entry<K, V> removeEntry(int index) {
            Entry<K, V> entry = entrys[index];
            // 该结点内部entrys左移
            for (int i = index; i < entrySize; ++i) {
                entrys[i] = entrys[i + 1];
            }
            // 删除最后一个entry
            entrys[entrySize] = null;
            // 如果该结点不是叶子结点，则需要调整children的位置
            if (!isLeaf()) {
                // 该结点内部子结点children左移，TODO:删除索引children[index]对应的子结点，会丢失对应entry右子结点的连接关系
                for (int i = index; i < entrySize; ++i) {
                    children[i] = children[i + 1];
                }
                // 删除最后一个子结点
                children[entrySize] = null;
            }
            entrySize--;
            return entry;
        }

        /**
         * 将entry向左移动一项，自动调整entrys,children的位置关系
         */
        public void leftShift() {
            // 该结点内部entrys左移
            for (int i = 1; i < entrySize; ++i) {
                entrys[i] = entrys[i + 1];
            }
            // 删除最后一个entry
            entrys[entrySize] = null;
            // 如果该结点不是叶子结点，则需要调整children的位置
            if (!isLeaf()) {
                // 该结点内部子结点children左移
                for (int i = 0; i < entrySize; ++i) {
                    children[i] = children[i + 1];
                }
                // 删除最后一个子结点
                children[entrySize] = null;
            }
            entrySize--;
        }

        /**
         * 在该结点中插入给定的项，
         * 该方法保证插入之后，其键值还是以非降序存放。
         * <p/>
         * 不过该方法的时间复杂度为O(t)。
         * <p/>
         * <b>注意：</b>B树中不允许键值重复。
         *
         * @param entry - 给定的键值
         * @return true，如果插入成功，false，如果插入失败
         */
        public Entry<K, V> insertEntry(Entry<K, V> entry) {
            SearchResult<V> result = searchKey(entry.getKey());
            if (result.isExist()) {
                // 如果存在，则修改对应的值
                Entry<K, V> oldEntry = entrys[result.getIndex()];
                entrys[result.getIndex()].setValue(entry.getValue());
                return oldEntry;
            } else {
                // 如果不存在，直接插入，返回null
                insertEntry(entry, result.getIndex());
                return null;
            }
        }

        /**
         * 在该结点中给定索引的位置插入给定的项，自动调整entrys的大小，自动调整对应子结点chilren
         *
         * @param entry - 给定的键值
         * @param index - 给定的索引
         */
        public void insertEntry(Entry<K, V> entry, int index) {
            // 将entrys右移，为插入的元素腾出位置，并调整children
            for (int i = entrySize; i >= index; --i) {
                entrys[i + 1] = entrys[i];
            }
            // 设置children的索引
            if (!isLeaf()) {
                // 子结点的索引从0开始，entrys的索引从1开始，子结点的索引比entrys多一个
                for (int i = entrySize; i >= index - 1; --i) {
                    children[i + 1] = children[i];
                }
            }
            entrys[index] = entry;
            entrySize++;
        }

        /**
         * 直接设置结点中给定索引位置的entry，TODO:不考虑自动调整entrys与children的顺序问题
         *
         * @param entry
         * @param index
         */
        public void setEntry(Entry<K, V> entry, int index) {
            entrys[index] = entry;
        }

        /**
         * 返回结点中给定索引的子结点。
         * <p/>
         * 你需要自己保证给定的索引是合法的。
         *
         * @param index - 给定的索引
         * @return 给定索引对应的子结点
         */
        public BTreeNode<K, V> childAt(int index) {
            if (isLeaf())
                throw new BTreeException("叶子结点没有子结点");
            return children[index];
        }

        /**
         * 直接设置结点中给定索引位置的child，TODO:不考虑自动调整entrys与children的顺序问题
         *
         * @param child
         * @param index
         */
        public void setChild(BTreeNode<K, V> child, int index) {
            if (isLeaf())
                throw new BTreeException("叶子结点没有子结点");
            // 设置父亲结点
            if (child != null)
                child.setParent(this);
            children[index] = child;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("entrySize:" + entrySize + "  [");
            // entrys下标从1开始，这里打印时预留一个位置，方便打印溢出结点信息
            for (int i = 1; i <= maxKeySize + 1; ++i) {
                if (entrys[i] == null) {
                    sb.append(i + "_null");
                } else {
                    sb.append(entrys[i].getKey());
                }
                if (i < maxKeySize + 1) {
                    sb.append(", ");
                }
            }
            sb.append("]");
            return sb.toString();
        }
    }

    // 默认的B树的最小度数DEFAULT_T
    private static final int DEFAULT_T = 2;

    /**
     * 根据算法导论第3版定义B树，t是B树的最小度数，且t >= 2
     * 根据B树的定义，B树的每个非根结点的关键字数n满足(t - 1) <= n <= (2t - 1)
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
     * B树的根结点
     */
    private BTreeNode<K, V> root;

    /**
     * 构造一颗B树，键值采用采用自然排序方式
     */
    public BTree() {
    }

    public BTree(int t) {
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
            throw new BTreeException("B树为空");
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
    private V search(BTreeNode<K, V> node, K key) {
        // 因为可能查找不到对应的key，所以这里返回null
        if (node == null) return null;
        SearchResult<V> result = node.searchKey(key);
        if (result.isExist())
            return result.getValue();
        else {
            if (node.isLeaf())
                return null;
            else
                // 因为result中存储的是大于key的索引信息，所以需要查找对应entry的左子结点
                return search(node.childAt(result.getIndex() - 1), key);
        }
    }

    /**
     * 分裂一个溢出子结点<code>childNode</code>。
     */
    private void splitNodeIfNecessary(BTreeNode<K, V> currentNode) {
        // 如果当前结点的entry数量小于等于maxKeySize，则不需要分裂
        if (currentNode.size() <= maxKeySize) return;
        // 获取当前结点的父结点
        BTreeNode<K, V> parentNode = currentNode.getParent();
        // 如果当前结点是根结点，则创建一个新的根结点
        if (parentNode == null) {
            parentNode = new BTreeNode<K, V>(t);
            parentNode.setLeaf(false);
            root = parentNode;

            // 创建分裂后的新结点-作为当前结点的右兄弟
            BTreeNode<K, V> rightSiblingNode = new BTreeNode<K, V>(t);
            rightSiblingNode.setLeaf(currentNode.isLeaf());

            // 提取溢出子结点的中间项，entry其索引为t，使其上移成为父结点的项
            Entry<K, V> midEntry = currentNode.entryAt(t);
            currentNode.setEntry(null, t);

            // 将溢出子结点中索引(索引从1开始，范围为1到2t)为[t + 1, 2t]的t项插入新的结点中
            for (int i = t + 1; i <= maxKeySize + 1; ++i) {
                rightSiblingNode.setEntry(currentNode.entryAt(i), i - t);
                currentNode.setEntry(null, i);
            }

            // 如果溢出子结点不是叶结点，则还需要处理其子结点
            if (!currentNode.isLeaf()) {
                for (int i = t; i <= maxKeySize + 1; ++i) {
                    // 将溢出子结点中索引(索引从0开始，范围为0到2t + 1)为[t, 2t + 1]的t + 1个子结点插入新的结点中
                    rightSiblingNode.setChild(currentNode.childAt(i), i - t);
                    // 删除溢出子结点中索引为[t, 2t + 1]的t + 1个子结点
                    currentNode.setChild(null, i);
                }
            }

            // 改变溢出子结点的entrySize
            currentNode.entrySize = t - 1;
            // 改变新结点的entrySize
            rightSiblingNode.entrySize = t;

            // 将entry插入父结点
            parentNode.setEntry(midEntry, 1);
            // TODO:建立父结点与当前结点的关系，需要先插入当前结点，再插入新结点
            parentNode.setChild(currentNode, 0);
            // 将新结点插入父结点
            parentNode.setChild(rightSiblingNode, 1);
            // 设置父结点的entrySize
            parentNode.entrySize = 1;
            return;
        } else {
            // TODO:获取当前结点在父结点中的索引，searchResult存储的索引是第一个大于等于key的索引，由于溢出结点的entrys的下标范围为[1, 2t]，children的下标范围为[0, 2t]，children的下标范围比entrys多一个，可画图思考，该searchResult.getIndex() - 1刚好是当前结点在父结点中在children中的索引
            SearchResult<V> searchResult = parentNode.searchKey(currentNode.entryAt(1).getKey());
            int index = searchResult.getIndex() - 1;

            // 创建分裂后的新结点-作为当前结点的右兄弟
            BTreeNode<K, V> rightSiblingNode = new BTreeNode<K, V>(t);
            rightSiblingNode.setLeaf(currentNode.isLeaf());

            // 提取溢出子结点的中间项，entry其索引为t，使其上移成为父结点的项
            Entry<K, V> midEntry = currentNode.entryAt(t);
            currentNode.setEntry(null, t);

            // 将溢出子结点中索引(索引从1开始，范围为1到2t)为[t + 1, 2t]的t项插入新的结点中
            for (int i = t + 1; i <= maxKeySize + 1; ++i) {
                rightSiblingNode.setEntry(currentNode.entryAt(i), i - t);
                currentNode.setEntry(null, i);
            }

            // 如果溢出子结点不是叶结点，则还需要处理其子结点
            if (!currentNode.isLeaf()) {
                for (int i = t; i <= maxKeySize + 1; ++i) {
                    // 将溢出子结点中索引(索引从0开始，范围为0到2t + 1)为[t, 2t + 1]的t + 1个子结点插入新的结点中
                    rightSiblingNode.setChild(currentNode.childAt(i), i - t);
                    // 删除溢出子结点中索引为[t, 2t + 1]的t + 1个子结点
                    currentNode.setChild(null, i);
                }
            }

            // 改变溢出子结点的entrySize
            currentNode.entrySize = t - 1;
            // 改变新结点的entrySize
            rightSiblingNode.entrySize = t;

            // 将entry插入父结点
            parentNode.insertEntry(midEntry);
            // 上移的midEntry在父结点中的位置，通过思考可以发现，上移entry的索引与当前结点在父结点中的索引相关，关系式为midEntryIndex = index + 1
            int midEntryIndex = index + 1;

            // 将新结点插入父结点
            parentNode.setChild(rightSiblingNode, midEntryIndex);

            // 递归向上调整父结点
            splitNodeIfNecessary(parentNode);
        }
    }

    /**
     * 在一个结点中插入给定的项。
     *
     * @param node  - 非满结点
     * @param entry - 给定的项
     * @return 如果B树中存在给定键关联的项，则返回删除的项，否则null
     */
    private V insert(BTreeNode<K, V> node, Entry<K, V> entry) {
        assert node.size() <= maxKeySize;
        if (node.isLeaf()) // 如果是叶子结点，直接插入
        {
            Entry<K, V> oldEntry = node.insertEntry(entry);
            splitNodeIfNecessary(node);
            return oldEntry != null ? oldEntry.getValue() : null;
        } else {
            //找到entry在给定结点应该插入的位置，那么entry应该插入该位置对应的子树中
            SearchResult<V> result = node.searchKey(entry.getKey());
            // 如果存在，覆盖oldEntry
            if (result.isExist()) {
                Entry<K, V> oldEntry = node.insertEntry(entry);
                return oldEntry.getValue();
            } else {
                // 如果不存在，向下递归插入
                // 因为result中存储的是大于key的索引信息，所以需要往对应entry的左子结点进行递归插入
                BTreeNode<K, V> childNode = node.childAt(result.getIndex() - 1);
                return insert(childNode, entry);
            }
        }
    }

    /**
     * 从以给定<code>node</code>为根的子树中删除与给定键关联的项。
     *
     * @param currentNode - 给定的结点
     * @param key         - 给定的键
     * @return 如果B树中存在给定键关联的项，则返回删除的项，否则null
     */
    private Entry<K, V> remove(BTreeNode<K, V> currentNode, K key) {
        // 如果没有找到对应的结点，直接返回null
        if (currentNode == null) {
            return null;
        }

        // 1.当前结点是叶子结点的情况
        if (currentNode.isLeaf()) {
            SearchResult<V> searchResult = currentNode.searchKey(key);
            // 1.1 当前结点存在对应key的entry
            if (searchResult.isExist()) {
                // 1.1.1 当前结点关键字数量大于最小关键字数量，则直接删除
                if (currentNode.size() > minKeySize) {
                    // 如果当前结点的entry数量大于最小值，则直接删除
                    Entry<K, V> oldEntry = currentNode.removeEntry(searchResult.getIndex());
                    return oldEntry;
                } else {// 1.1.2 TODO:当前结点关键字数量"等于"最小关键字数量，因为B树的性质是非根结点的关键字数n满足(t - 1) <= n <= (2t - 1)，其中 t >= 2, 所以当前结点的数量只能是最小值
                    BTreeNode parent = currentNode.getParent();
                    // 1.1.2.1 如果当前结点的父结点为空，则说明当前结点是根结点，既是根结点，又是叶子结点，则可以直接删除
                    if (parent == null) {
                        return currentNode.removeEntry(searchResult.getIndex());
                    } else {
                        /**
                         * 1.1.2.2 TODO:当前结点父结点不为空，则需要寻求父亲结点和左右兄弟结点的帮助
                         *              疑问：为啥需要父亲结点和兄弟结点，两个结点的帮助呢？只依靠父亲结点不可以吗？
                         *              回答：
                         *                   1.如果向父亲结点借一个entry，父亲结点的entry数量也会减少1，可能会导致父亲结点的entry数量小于最小值
                         *                   2.如果父亲结点的entry数量足够，向父亲结点借一个entry之后，则父亲结点和兄弟结点的大小关系就会被打破（如果不改变兄弟结点在父亲结点的位置，则兄弟结点与父亲结点中的关键字就无法维持之前的大小关系），为了不改变B树性质，则需要将当前结点和兄弟结点进行合并，这样的话就太复杂，因为需要改变原本的树形结构
                         */

                        // TODO:获取当前结点在父结点中的索引，searchResult存储的索引是第一个大于等于key的索引，由于溢出结点的entrys的下标范围为[1, 2t]，children的下标范围为[0, 2t]，children的下标范围比entrys多一个，可画图思考，该searchResult.getIndex() - 1刚好是当前结点在父结点中在children中的索引
                        SearchResult<V> searchResultTemp = parent.searchKey(currentNode.entryAt(1).getKey());
                        int index = searchResultTemp.getIndex() - 1;

                        // 试图获取当前结点的左右兄弟
                        BTreeNode<K, V> leftSiblingNode = null, rightSiblingNode = null;
                        if (index > 0) {
                            leftSiblingNode = parent.childAt(index - 1);
                        }
                        if (index < parent.size()) {
                            rightSiblingNode = parent.childAt(index + 1);
                        }

                        /**
                         * 1.1.2.2.1 试图"单独"寻求当前结点左兄弟结点的帮助
                         * TODO: 如果左兄弟结点的entry数量大于最小值，则可以借一个entry
                         *       聚集左兄弟结点中的最大entry1，父亲结点中分割左兄弟结点与当前结点的entry2 = parent.entryAt(index)，当前结点中的最小entry3
                         *       将父亲结点右旋，entry1上移到父亲结点中entry2的位置，entry2下移到当前结点中entry3的位置，entry3右移一项
                         *       上述操作没有破坏原有的树形结构，且满足B树的性质，随即只需要删除当前结点中对应的待删除entry(说明：这里的entry可能不等于上述的entry3)
                         */
                        if (leftSiblingNode != null && leftSiblingNode.size() > minKeySize) {
                            // 将父结点的entry下移到当前结点中
                            currentNode.addEntry(parent.entryAt(index));
                            // 将左兄弟结点的最后一个entry上移到父结点中
                            parent.setEntry(leftSiblingNode.entryAt(leftSiblingNode.size()), index);
                            // 删除左兄弟结点的最后一个entry
                            leftSiblingNode.removeEntry(leftSiblingNode.size());
                            return currentNode.removeEntry(key);
                        } else if (rightSiblingNode != null && rightSiblingNode.size() > minKeySize) {
                            /**
                             * 1.1.2.2.2 试图"单独"寻求当前结点右兄弟结点的帮助
                             * TODO: 如果右兄弟结点的entry数量大于最小值，则可以借一个entry
                             *       聚集右兄弟结点中的最小entry1，父亲结点中分割右兄弟结点与当前结点的entry2 = parent.entryAt(index)，当前结点中的最大entry3
                             *       将父亲结点左旋，entry1上移到父亲结点中entry2的位置，entry2下移到当前结点中entry3的右边位置
                             *       上述操作没有破坏原有的树形结构，且满足B树的性质，随即只需要删除当前结点中对应的待删除entry(说明：这里的entry可能不等于上述的entry3)
                             */
                            // 将父结点的entry下移到当前结点中
                            currentNode.addEntry(parent.entryAt(index + 1));
                            // 将右兄弟结点的第一个entry上移到父结点中
                            parent.setEntry(rightSiblingNode.entryAt(1), index + 1);
                            // 删除右兄弟结点的第一个entry
                            rightSiblingNode.removeEntry(1);
                            return currentNode.removeEntry(key);
                        } else if (leftSiblingNode != null && rightSiblingNode == null) {
                            /**
                             * 1.1.2.2.3 TODO:当前结点只有左兄弟，没有右兄弟，则当前结点是最右边的结点，需要将当前结点，左兄弟结点，父亲结点中分割左兄弟结点与当前结点的entry进行合并
                             */
                            BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                            mergeNode.setLeaf(true);
                            // 将左兄弟结点中的所有entry添加到合并结点中
                            for (int i = 1; i <= leftSiblingNode.size(); ++i) {
                                mergeNode.addEntry(leftSiblingNode.entryAt(i));
                                leftSiblingNode.setEntry(null, i);
                            }
                            // 将父亲结点中分割左兄弟结点与当前结点的entry添加到合并结点中
                            mergeNode.addEntry(parent.entryAt(index));
                            // 将当前结点中的所有entry添加到合并结点中
                            for (int i = 1; i <= currentNode.size(); ++i) {
                                mergeNode.addEntry(currentNode.entryAt(i));
                                currentNode.setEntry(null, i);
                            }
                            // 删除父亲结点中分割左兄弟结点与当前结点的entry
                            parent.removeEntry(index);
                            // 删除父亲结点与左兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                            leftSiblingNode.setParent(null);
                            // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                            currentNode.setParent(null);
                            // 添加父亲结点与合并结点mergeNode的连接
                            parent.setChild(mergeNode, index - 1);
                            // TODO:删除对应key的entry
                            Entry<K, V> oldEntry = mergeNode.removeEntry(key);
                            // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                            adjustNodeIfNecessaryAfterRemove(parent);
                            return oldEntry;
                        } else if (leftSiblingNode == null && rightSiblingNode != null) {
                            /**
                             * 1.1.2.2.4 TODO:当前结点只有右兄弟，没有左兄弟，则当前结点是最左边的结点，需要将当前结点，右兄弟结点，父亲结点中分割右兄弟结点与当前结点的entry进行合并
                             */
                            BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                            mergeNode.setLeaf(true);
                            // 将当前结点中的所有entry添加到合并结点中
                            for (int i = 1; i <= currentNode.size(); ++i) {
                                mergeNode.addEntry(currentNode.entryAt(i));
                                currentNode.setEntry(null, i);
                            }
                            // 将父亲结点中分割右兄弟结点与当前结点的entry添加到合并结点中
                            mergeNode.addEntry(parent.entryAt(index + 1));
                            // 将右兄弟结点中的所有entry添加到合并结点中
                            for (int i = 1; i <= rightSiblingNode.size(); ++i) {
                                mergeNode.addEntry(rightSiblingNode.entryAt(i));
                                rightSiblingNode.setEntry(null, i);
                            }
                            // 删除父亲结点中分割右兄弟结点与当前结点的entry
                            parent.removeEntry(index + 1);
                            // 删除父亲结点与右兄弟结点相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                            rightSiblingNode.setParent(null);
                            // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                            currentNode.setParent(null);
                            // 添加父亲结点与合并结点mergeNode的连接
                            parent.setChild(mergeNode, index);
                            // TODO:删除对应key的entry
                            Entry<K, V> oldEntry = mergeNode.removeEntry(key);
                            // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                            adjustNodeIfNecessaryAfterRemove(parent);
                            return oldEntry;
                        } else if (leftSiblingNode != null && rightSiblingNode != null) {
                            /**
                             * 1.1.2.2.5 TODO:当前结点同时有左右兄弟，则当前结点是中间结点，任选一个兄弟结点进行合并，即便是1.1.2.2.3或1.1.2.2.4的情况
                             */
                            boolean enableLeftSibling = true;//这里默认选择左兄弟结点
                            if (enableLeftSibling) {
                                /**
                                 * TODO:转换为情况1.1.2.2.3,当前结点只有左兄弟，没有右兄弟，则当前结点是最右边的结点，需要将当前结点，左兄弟结点，父亲结点中分割左兄弟结点与当前结点的entry进行合并
                                 */
                                BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                                mergeNode.setLeaf(true);
                                // 将左兄弟结点中的所有entry添加到合并结点中
                                for (int i = 1; i <= leftSiblingNode.size(); ++i) {
                                    mergeNode.addEntry(leftSiblingNode.entryAt(i));
                                    leftSiblingNode.setEntry(null, i);
                                }
                                // 将父亲结点中分割左兄弟结点与当前结点的entry添加到合并结点中
                                mergeNode.addEntry(parent.entryAt(index));
                                // 将当前结点中的所有entry添加到合并结点中
                                for (int i = 1; i <= currentNode.size(); ++i) {
                                    mergeNode.addEntry(currentNode.entryAt(i));
                                    currentNode.setEntry(null, i);
                                }
                                // 删除父亲结点中分割左兄弟结点与当前结点的entry
                                parent.removeEntry(index);
                                // 删除父亲结点与左兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                                leftSiblingNode.setParent(null);
                                // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                                currentNode.setParent(null);
                                // 添加父亲结点与合并结点mergeNode的连接
                                parent.setChild(mergeNode, index - 1);
                                // TODO:删除对应key的entry
                                Entry<K, V> oldEntry = mergeNode.removeEntry(key);
                                // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                                adjustNodeIfNecessaryAfterRemove(parent);
                                return oldEntry;
                            } else {
                                /**
                                 * TODO:转换为情况1.1.2.2.4,当前结点只有右兄弟，没有左兄弟，则当前结点是最左边的结点，需要将当前结点，右兄弟结点，父亲结点中分割右兄弟结点与当前结点的entry进行合并
                                 */
                                BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                                mergeNode.setLeaf(true);
                                // 将当前结点中的所有entry添加到合并结点中
                                for (int i = 1; i <= currentNode.size(); ++i) {
                                    mergeNode.addEntry(currentNode.entryAt(i));
                                    currentNode.setEntry(null, i);
                                }
                                // 将父亲结点中分割右兄弟结点与当前结点的entry添加到合并结点中
                                mergeNode.addEntry(parent.entryAt(index + 1));
                                // 将右兄弟结点中的所有entry添加到合并结点中
                                for (int i = 1; i <= rightSiblingNode.size(); ++i) {
                                    mergeNode.addEntry(rightSiblingNode.entryAt(i));
                                    rightSiblingNode.setEntry(null, i);
                                }
                                // 删除父亲结点中分割右兄弟结点与当前结点的entry
                                parent.removeEntry(index + 1);
                                // 删除父亲结点与右兄弟结点相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                                rightSiblingNode.setParent(null);
                                // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                                currentNode.setParent(null);
                                // 添加父亲结点与合并结点mergeNode的连接
                                parent.setChild(mergeNode, index);
                                // TODO:删除对应key的entry
                                Entry<K, V> oldEntry = mergeNode.removeEntry(key);
                                // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                                adjustNodeIfNecessaryAfterRemove(parent);
                                return oldEntry;
                            }
                        }
                    }
                }
            }
        } else {
            // 2.当前结点是非叶子结点的情况
            SearchResult<V> searchResult = currentNode.searchKey(key);
            if (searchResult.isExist()) {
                // 如果当前结点中存在对应key的entry，找到对应的entry的前驱和后继子结点
                BTreeNode<K, V> predecessorNode = findPredecessorNode(currentNode, key);
                BTreeNode<K, V> successorNode = findSuccessorNode(currentNode, key);
                // 2.1 如果前驱结点的entry数量大于最小值，则可以借一个entry，交换对应entry
                if (predecessorNode.size() > minKeySize) {
                    // 将前驱结点中的最后一个entry上移到当前结点中
                    currentNode.setEntry(predecessorNode.entryAt(predecessorNode.size()), searchResult.getIndex());
                    // 删除前驱结点中的最后一个entry
                    return predecessorNode.removeEntry(predecessorNode.size());
                } else if (successorNode.size() > minKeySize) {// 2.2 如果后继结点的entry数量大于最小值，则可以借一个entry，交换对应entry
                    // 将后继结点中的第一个entry上移到当前结点中
                    currentNode.setEntry(successorNode.entryAt(1), searchResult.getIndex());
                    // 删除后继结点中的第一个entry
                    return successorNode.removeEntry(1);
                } else {
                    // 2.3 前驱和后继结点的entry数量都等于最小值，任选一个结点交换父结点与子结点的entry，然后变为删除叶子结点的情况
                    boolean enablePredecessor = true;//这里默认选择前驱结点
                    if (enablePredecessor) {
                        // 2.3.1 将前驱结点的entry赋值给当前结点，然后删除前驱结点对应的entry，TODO:这里不能交换entry，如果交换了entry，可能会破坏B树的有序性，会影响二分计算索引
                        Entry<K, V> currentNodeEntry = currentNode.entryAt(searchResult.getIndex());
                        currentNode.setEntry(predecessorNode.entryAt(predecessorNode.size()), searchResult.getIndex());
                        return remove(predecessorNode, predecessorNode.entryAt(predecessorNode.size()).getKey());
                    } else {
                        // 2.3.2 将后继结点的entry赋值给当前结点，然后删除后继结点对应的entry，TODO:这里不能交换entry，如果交换了entry，可能会破坏B树的有序性，会影响二分计算索引
                        Entry<K, V> currentNodeEntry = currentNode.entryAt(searchResult.getIndex());
                        currentNode.setEntry(successorNode.entryAt(1), searchResult.getIndex());
                        return remove(successorNode, successorNode.entryAt(1).getKey());
                    }
                }
            } else {
                // 如果不存在，向下递归删除
                BTreeNode<K, V> childNode = currentNode.childAt(searchResult.getIndex() - 1);
                return remove(childNode, key);
            }
        }
        return null;
    }

    /**
     * 查找给定结点中小于key的最大结点，即key的前驱结点
     *
     * @param currentNode
     * @param key
     * @return
     */
    private BTreeNode<K, V> findPredecessorNode(BTreeNode<K, V> currentNode, K key) {
        // TODO:searchResult存储的索引是第一个大于等于key的索引
        SearchResult<V> searchResult = currentNode.searchKey(key);
        // 如果存在，找到前驱结点的入口结点
        BTreeNode<K, V> startNode = currentNode.childAt(searchResult.getIndex() - 1);
        // 遍历循环查找前驱结点
        BTreeNode<K, V> loopNode = startNode;
        while (loopNode != null && !loopNode.isLeaf()) {
            // 找到最右子结点进行遍历
            loopNode = loopNode.childAt(loopNode.size());
        }
        return loopNode;
    }

    /**
     * 查找给定结点中大于key的最小结点，即key的后继结点
     *
     * @param currentNode
     * @param key
     * @return
     */
    private BTreeNode<K, V> findSuccessorNode(BTreeNode<K, V> currentNode, K key) {
        // TODO:searchResult存储的索引是第一个大于等于key的索引
        SearchResult<V> searchResult = currentNode.searchKey(key);
        // 找到后驱结点的入口结点
        BTreeNode<K, V> startNode = currentNode.childAt(searchResult.getIndex());
        // 遍历循环查找后驱结点
        BTreeNode<K, V> loopNode = startNode;
        while (loopNode != null && !loopNode.isLeaf()) {
            // 找到最左子结点进行遍历
            loopNode = loopNode.childAt(0);
        }
        return loopNode;
    }

    /**
     * 在删除后调整对应结点，如果当前结点的entry数量小于最小值，则需要进行调整
     *
     * @param currentNode
     */
    private void adjustNodeIfNecessaryAfterRemove(BTreeNode currentNode) {
        // 获取当前结点的父结点
        BTreeNode parent = currentNode.getParent();
        // 1.如果当前结点的entry数量大于等于最小值，则不需要进行调整
        if (currentNode.size() >= minKeySize) {
            return;
        } else if (parent == null && currentNode.size() > 0 && currentNode.size() < minKeySize) {// TODO:2.如果当前结点的entry数量n满足 0 < n < minKeySize，且当前结点是根结点时，则也不需要进行调整
            return;
        } else if (parent == null && currentNode.size() == 0) {// TODO:3.如果当前结点的entry数量为0，且当前结点是根结点时，则需要进行调整，将其子结点设置为根结点
            // 修改父子结点的连接关系，方便GC
            BTreeNode childNode = currentNode.childAt(0);
            currentNode.setChild(null, 0);
            childNode.setParent(null);
            // 设置新的根结点
            root = childNode;
            return;
        } else if (parent != null && currentNode.size() + 1 < minKeySize) {// TODO:4.如果当前结点的entry数量加一小于minKeySize，且当前结点不是根结点时，则需要跟兄弟结点进行合并调整，因为向兄弟结点借一个关键字也不能维持形态，所以只能合并
            // 求当前结点在父结点的索引
            int index = 0;
            if (currentNode.size() >= 1){
                // TODO:如果当前结点有关键字，可以通过计算获取当前结点在父结点中的索引，searchResult存储的索引是第一个大于等于key的索引，由于溢出结点的entrys的下标范围为[1, 2t]，children的下标范围为[0, 2t]，children的下标范围比entrys多一个，可画图思考，该searchResult.getIndex() - 1刚好是当前结点在父结点中在children中的索引
                SearchResult<V> searchResultTemp = parent.searchKey(currentNode.entryAt(1).getKey());
                index = searchResultTemp.getIndex() - 1;
            }else {
                // TODO:因为该结点没有关键字，需要通过直接遍历的方式获取在父结点的索引
                while (index <= parent.size() && parent.childAt(index) != currentNode) {
                    index++;
                }
            }

            // 试图获取当前结点的左右兄弟
            BTreeNode<K, V> leftSiblingNode = null, rightSiblingNode = null;
            if (index > 0) {
                leftSiblingNode = parent.childAt(index - 1);
            }
            if (index < parent.size()) {
                rightSiblingNode = parent.childAt(index + 1);
            }

            // TODO:4.1 如果只有左兄弟，没有右兄弟，则说明当前结点是最右边的结点
            if (leftSiblingNode != null && rightSiblingNode == null) {
                // 将当前结点，左兄弟结点，父亲结点中分割左兄弟结点与当前结点的entry进行合并
                BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                mergeNode.setLeaf(currentNode.isLeaf());
                // 将左兄弟结点中的所有entry添加到合并结点中
                for (int i = 1; i <= leftSiblingNode.size(); ++i) {
                    mergeNode.addEntry(leftSiblingNode.entryAt(i));
                    leftSiblingNode.setEntry(null, i);
                }
                // 将父亲结点中分割左兄弟结点与当前结点的entry添加到合并结点中
                mergeNode.addEntry(parent.entryAt(index));
                // 将当前结点中的所有entry添加到合并结点中
                for (int i = 1; i <= currentNode.size(); ++i) {
                    mergeNode.addEntry(currentNode.entryAt(i));
                    currentNode.setEntry(null, i);
                }
                // 如果当前结点不是叶子结点，则还需要处理其子结点
                if (!currentNode.isLeaf()) {
                    // 将左兄弟结点和当前结点中的所有子结点添加到合并结点中，索引从0开始，范围为[0, mergeNode.size()]
                    for (int i = 0; i <= mergeNode.size(); i++) {
                        if (i <= leftSiblingNode.size()) {
                            mergeNode.setChild(leftSiblingNode.childAt(i), i);
                            leftSiblingNode.setChild(null, i);
                        } else {
                            // TODO:这里i - leftSiblingNode.size() - 1式子中的减一操作是为了让当前结点中的子结点们下标从0开始
                            mergeNode.setChild(currentNode.childAt(i - leftSiblingNode.size() - 1), i);
                            currentNode.setChild(null, i - leftSiblingNode.size() - 1);
                        }
                    }
                }
                // 删除父亲结点中分割左兄弟结点与当前结点的entry
                parent.removeEntry(index);
                // 删除父亲结点与左兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                leftSiblingNode.setParent(null);
                // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                currentNode.setParent(null);
                // 添加父亲结点与合并结点mergeNode的连接
                parent.setChild(mergeNode, index - 1);
                // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                adjustNodeIfNecessaryAfterRemove(parent);
            } else if (leftSiblingNode == null && rightSiblingNode != null) {// TODO:4.2 如果没有左兄弟，只有右兄弟，则说明当前结点是最左边的结点
                // 将当前结点，右兄弟结点，父亲结点中分割右兄弟结点与当前结点的entry进行合并
                BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                mergeNode.setLeaf(currentNode.isLeaf());
                // 将当前结点中的所有entry添加到合并结点中
                for (int i = 1; i <= currentNode.size(); ++i) {
                    mergeNode.addEntry(currentNode.entryAt(i));
                    currentNode.setEntry(null, i);
                }
                // 将父亲结点中分割右兄弟结点与当前结点的entry添加到合并结点中
                mergeNode.addEntry(parent.entryAt(index + 1));
                // 将右兄弟结点中的所有entry添加到合并结点中
                for (int i = 1; i <= rightSiblingNode.size(); ++i) {
                    mergeNode.addEntry(rightSiblingNode.entryAt(i));
                    rightSiblingNode.setEntry(null, i);
                }
                // 如果当前结点不是叶子结点，则还需要处理其子结点
                if (!currentNode.isLeaf()) {
                    // 将右兄弟结点和当前结点中的所有子结点添加到合并结点中，索引从0开始，范围为[0, mergeNode.size()]
                    for (int i = 0; i <= mergeNode.size(); i++) {
                        if (i <= currentNode.size()) {
                            mergeNode.setChild(currentNode.childAt(i), i);
                            currentNode.setChild(null, i);
                        } else {
                            // TODO:这里i - currentNode.size() - 1式子中的减一操作是为了让右兄弟结点中的子结点们下标从0开始
                            mergeNode.setChild(rightSiblingNode.childAt(i - currentNode.size() - 1), i);
                            rightSiblingNode.setChild(null, i - currentNode.size() - 1);
                        }
                    }
                }
                // 删除父亲结点中分割右兄弟结点与当前结点的entry
                parent.removeEntry(index + 1);
                // 删除父亲结点与右兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                rightSiblingNode.setParent(null);
                // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                currentNode.setParent(null);
                // 添加父亲结点与合并结点mergeNode的连接
                parent.setChild(mergeNode, index);
                // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                adjustNodeIfNecessaryAfterRemove(parent);
            } else if (leftSiblingNode != null && rightSiblingNode != null) {
                // TODO:4.3 如果同时有左右兄弟，则当前结点是中间结点，任选一个兄弟结点进行合并，即便是5.1或5.2的情况
                boolean enableLeftSibling = true;//这里默认选择左兄弟结点
                if (enableLeftSibling) {
                    // 情况4.1
                    BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                    mergeNode.setLeaf(currentNode.isLeaf());
                    // 将左兄弟结点中的所有entry添加到合并结点中
                    for (int i = 1; i <= leftSiblingNode.size(); ++i) {
                        mergeNode.addEntry(leftSiblingNode.entryAt(i));
                        leftSiblingNode.setEntry(null, i);
                    }
                    // 将父亲结点中分割左兄弟结点与当前结点的entry添加到合并结点中
                    mergeNode.addEntry(parent.entryAt(index));
                    // 将当前结点中的所有entry添加到合并结点中
                    for (int i = 1; i <= currentNode.size(); ++i) {
                        mergeNode.addEntry(currentNode.entryAt(i));
                        currentNode.setEntry(null, i);
                    }
                    // 如果当前结点不是叶子结点，则还需要处理其子结点
                    if (!currentNode.isLeaf()) {
                        // 将左兄弟结点和当前结点中的所有子结点添加到合并结点中，索引从0开始，范围为[0, mergeNode.size()]
                        for (int i = 0; i <= mergeNode.size(); i++) {
                            if (i <= leftSiblingNode.size()) {
                                mergeNode.setChild(leftSiblingNode.childAt(i), i);
                                leftSiblingNode.setChild(null, i);
                            } else {
                                // TODO:这里i - leftSiblingNode.size() - 1式子中的减一操作是为了让当前结点中的子结点们下标从0开始
                                mergeNode.setChild(currentNode.childAt(i - leftSiblingNode.size() - 1), i);
                                currentNode.setChild(null, i - leftSiblingNode.size() - 1);
                            }
                        }
                    }
                    // 删除父亲结点中分割左兄弟结点与当前结点的entry
                    parent.removeEntry(index);
                    // 删除父亲结点与左兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                    leftSiblingNode.setParent(null);
                    // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                    currentNode.setParent(null);
                    // 添加父亲结点与合并结点mergeNode的连接
                    parent.setChild(mergeNode, index - 1);
                    // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                    adjustNodeIfNecessaryAfterRemove(parent);
                } else {
                    // 情况4.2
                    BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                    mergeNode.setLeaf(currentNode.isLeaf());
                    // 将当前结点中的所有entry添加到合并结点中
                    for (int i = 1; i <= currentNode.size(); ++i) {
                        mergeNode.addEntry(currentNode.entryAt(i));
                        currentNode.setEntry(null, i);
                    }
                    // 将父亲结点中分割右兄弟结点与当前结点的entry添加到合并结点中
                    mergeNode.addEntry(parent.entryAt(index + 1));
                    // 将右兄弟结点中的所有entry添加到合并结点中
                    for (int i = 1; i <= rightSiblingNode.size(); ++i) {
                        mergeNode.addEntry(rightSiblingNode.entryAt(i));
                        rightSiblingNode.setEntry(null, i);
                    }
                    // 如果当前结点不是叶子结点，则还需要处理其子结点
                    if (!currentNode.isLeaf()) {
                        // 将右兄弟结点和当前结点中的所有子结点添加到合并结点中，索引从0开始，范围为[0, mergeNode.size()]
                        for (int i = 0; i <= mergeNode.size(); i++) {
                            if (i <= currentNode.size()) {
                                mergeNode.setChild(currentNode.childAt(i), i);
                                currentNode.setChild(null, i);
                            } else {
                                // TODO:这里i - currentNode.size() - 1式子中的减一操作是为了让右兄弟结点中的子结点们下标从0开始
                                mergeNode.setChild(rightSiblingNode.childAt(i - currentNode.size() - 1), i);
                                rightSiblingNode.setChild(null, i - currentNode.size() - 1);
                            }
                        }
                    }
                    // 删除父亲结点中分割右兄弟结点与当前结点的entry
                    parent.removeEntry(index + 1);
                    // 删除父亲结点与右兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                    rightSiblingNode.setParent(null);
                    // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                    currentNode.setParent(null);
                    // 添加父亲结点与合并结点mergeNode的连接
                    parent.setChild(mergeNode, index);
                    // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                    adjustNodeIfNecessaryAfterRemove(parent);
                }
            }
            return;
        } else if (parent != null && currentNode.size() + 1 == minKeySize) {// TODO:5.如果当前结点的entry数量n满足 0 < n < minKeySize，且当前结点"不是"根结点时，则需要进行调整，需要寻求父结点与兄弟结点的帮助
            // 求当前结点在父结点的索引
            int index = 0;
            if (currentNode.size() >= 1){
                // TODO:如果当前结点有关键字，可以通过计算获取当前结点在父结点中的索引，searchResult存储的索引是第一个大于等于key的索引，由于溢出结点的entrys的下标范围为[1, 2t]，children的下标范围为[0, 2t]，children的下标范围比entrys多一个，可画图思考，该searchResult.getIndex() - 1刚好是当前结点在父结点中在children中的索引
                SearchResult<V> searchResultTemp = parent.searchKey(currentNode.entryAt(1).getKey());
                index = searchResultTemp.getIndex() - 1;
            }else {
                // TODO:因为该结点没有关键字，需要通过直接遍历的方式获取在父结点的索引
                while (index <= parent.size() && parent.childAt(index) != currentNode) {
                    index++;
                }
            }

            // 试图获取当前结点的左右兄弟
            BTreeNode<K, V> leftSiblingNode = null, rightSiblingNode = null;
            if (index > 0) {
                leftSiblingNode = parent.childAt(index - 1);
            }
            if (index < parent.size()) {
                rightSiblingNode = parent.childAt(index + 1);
            }

            // TODO:5.1 如果只有左兄弟，没有右兄弟，则说明当前结点是最右边的结点
            if (leftSiblingNode != null && rightSiblingNode == null) {
                /**
                 * TODO:5.1.1 如果左兄弟结点的entry数量大于最小值，则可以借一个entry，通过父结点右旋，改变对应entry的位置就能保持原有树形结构
                 *            聚焦父结点中分割左兄弟结点与当前结点的entry1，左兄弟结点中的最后一个entry2，当前结点的第一个entry3，右旋entry1，entry2上移到父结点中entry1的位置，entry1下移到当前结点中entry3的位置，entry3右移一项
                 */
                if (leftSiblingNode.size() > minKeySize) {
                    // 将父结点的entry下移到当前结点中
                    currentNode.insertEntry(parent.entryAt(index));
                    // 将左兄弟结点的最后一个entry上移到父结点中
                    parent.setEntry(leftSiblingNode.entryAt(leftSiblingNode.size()), index);
                    // 设置当前结点不是叶子结点，需要考虑到子结点的连接关系，将左兄弟结点的最后一个子结点设置为当前结点的第一个子结点
                    if (!currentNode.isLeaf()) {
                        currentNode.setChild(leftSiblingNode.childAt(leftSiblingNode.size()), 0);
                        leftSiblingNode.setChild(null, leftSiblingNode.size());
                    }
                    // 删除左兄弟结点的最后一个entry
                    leftSiblingNode.removeEntry(leftSiblingNode.size());
                    return;
                } else {
                    // TODO:5.1.2 如果左兄弟结点的entry数量等于最小值，将当前结点，左兄弟结点，父亲结点中分割左兄弟结点与当前结点的entry进行合并
                    BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                    mergeNode.setLeaf(currentNode.isLeaf());
                    // 将左兄弟结点中的所有entry添加到合并结点中
                    for (int i = 1; i <= leftSiblingNode.size(); ++i) {
                        mergeNode.addEntry(leftSiblingNode.entryAt(i));
                        leftSiblingNode.setEntry(null, i);
                    }
                    // 将父亲结点中分割左兄弟结点与当前结点的entry添加到合并结点中
                    mergeNode.addEntry(parent.entryAt(index));
                    // 将当前结点中的所有entry添加到合并结点中
                    for (int i = 1; i <= currentNode.size(); ++i) {
                        mergeNode.addEntry(currentNode.entryAt(i));
                        currentNode.setEntry(null, i);
                    }
                    // 如果当前结点不是叶子结点，则还需要处理其子结点
                    if (!currentNode.isLeaf()) {
                        // 将左兄弟结点和当前结点中的所有子结点添加到合并结点中，索引从0开始，范围为[0, mergeNode.size()]
                        for (int i = 0; i <= mergeNode.size(); i++) {
                            if (i <= leftSiblingNode.size()) {
                                mergeNode.setChild(leftSiblingNode.childAt(i), i);
                                leftSiblingNode.setChild(null, i);
                            } else {
                                // TODO:这里i - leftSiblingNode.size() - 1式子中的减一操作是为了让当前结点中的子结点们下标从0开始
                                mergeNode.setChild(currentNode.childAt(i - leftSiblingNode.size() - 1), i);
                                currentNode.setChild(null, i - leftSiblingNode.size() - 1);
                            }
                        }
                    }
                    // 删除父亲结点中分割左兄弟结点与当前结点的entry
                    parent.removeEntry(index);
                    // 删除父亲结点与左兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                    leftSiblingNode.setParent(null);
                    // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                    currentNode.setParent(null);
                    // 添加父亲结点与合并结点mergeNode的连接
                    parent.setChild(mergeNode, index - 1);
                    // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                    adjustNodeIfNecessaryAfterRemove(parent);
                }
            } else if (leftSiblingNode == null && rightSiblingNode != null) {// TODO:5.2 如果没有左兄弟，只有右兄弟，则说明当前结点是最左边的结点
                /**
                 * TODO:5.2.1 如果右兄弟结点的entry数量大于最小值，则可以借一个entry，通过父结点左旋，改变对应entry的位置就能保持原有树形结构
                 *            聚焦父结点中分割右兄弟结点与当前结点的entry1，右兄弟结点中的第一个entry2，当前结点的最后一个entry3，左旋entry1，entry2上移到父结点中entry1的位置，entry1下移到当前结点中entry3的右边位置
                 */
                if (rightSiblingNode.size() > minKeySize) {
                    // 将父结点的entry下移到当前结点中
                    currentNode.insertEntry(parent.entryAt(index + 1));
                    // 将右兄弟结点的第一个entry上移到父结点中
                    parent.setEntry(rightSiblingNode.entryAt(1), index + 1);
                    // 设置当前结点不是叶子结点，需要考虑到子结点的连接关系，将右兄弟结点的第一个子结点设置为当前结点的最后一个子结点
                    if (!currentNode.isLeaf()) {
                        currentNode.setChild(rightSiblingNode.childAt(0), currentNode.size());
                        rightSiblingNode.setChild(null, 0);
                    }
                    // 删除右兄弟结点的第一个entry，TODO：removeEntry方法会丢失对应entry右子结点的连接关系，所以这里不能用removeEntry方法
                    rightSiblingNode.leftShift();
                    return;
                } else {
                    // TODO:5.2.2 如果右兄弟结点的entry数量等于最小值，将当前结点，右兄弟结点，父亲结点中分割右兄弟结点与当前结点的entry进行合并
                    BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                    mergeNode.setLeaf(currentNode.isLeaf());
                    // 将当前结点中的所有entry添加到合并结点中
                    for (int i = 1; i <= currentNode.size(); ++i) {
                        mergeNode.addEntry(currentNode.entryAt(i));
                        currentNode.setEntry(null, i);
                    }
                    // 将父亲结点中分割右兄弟结点与当前结点的entry添加到合并结点中
                    mergeNode.addEntry(parent.entryAt(index + 1));
                    // 将右兄弟结点中的所有entry添加到合并结点中
                    for (int i = 1; i <= rightSiblingNode.size(); ++i) {
                        mergeNode.addEntry(rightSiblingNode.entryAt(i));
                        rightSiblingNode.setEntry(null, i);
                    }
                    // 如果当前结点不是叶子结点，则还需要处理其子结点
                    if (!currentNode.isLeaf()) {
                        // 将右兄弟结点和当前结点中的所有子结点添加到合并结点中，索引从0开始，范围为[0, mergeNode.size()]
                        for (int i = 0; i <= mergeNode.size(); i++) {
                            if (i <= currentNode.size()) {
                                mergeNode.setChild(currentNode.childAt(i), i);
                                currentNode.setChild(null, i);
                            } else {
                                // TODO:这里i - currentNode.size() - 1式子中的减一操作是为了让右兄弟结点中的子结点们下标从0开始
                                mergeNode.setChild(rightSiblingNode.childAt(i - currentNode.size() - 1), i);
                                rightSiblingNode.setChild(null, i - currentNode.size() - 1);
                            }
                        }
                    }
                    // 删除父亲结点中分割右兄弟结点与当前结点的entry
                    parent.removeEntry(index + 1);
                    // 删除父亲结点与右兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                    rightSiblingNode.setParent(null);
                    // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                    currentNode.setParent(null);
                    // 添加父亲结点与合并结点mergeNode的连接
                    parent.setChild(mergeNode, index);
                    // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                    adjustNodeIfNecessaryAfterRemove(parent);
                }
            } else if (leftSiblingNode != null && rightSiblingNode != null) {
                // TODO:5.3 如果同时有左右兄弟，则当前结点是中间结点，任选一个兄弟结点进行合并，即便是5.1或5.2的情况
                boolean enableLeftSibling = true;//这里默认选择左兄弟结点
                if (enableLeftSibling) {
                    // 情况5.1
                    if (leftSiblingNode.size() > minKeySize) {
                        // 将父结点的entry下移到当前结点中
                        currentNode.insertEntry(parent.entryAt(index));
                        // 将左兄弟结点的最后一个entry上移到父结点中
                        parent.setEntry(leftSiblingNode.entryAt(leftSiblingNode.size()), index);
                        // 设置当前结点不是叶子结点，需要考虑到子结点的连接关系，将左兄弟结点的最后一个子结点设置为当前结点的第一个子结点
                        if (!currentNode.isLeaf()) {
                            currentNode.setChild(leftSiblingNode.childAt(leftSiblingNode.size()), 0);
                            leftSiblingNode.setChild(null, leftSiblingNode.size());
                        }
                        // 删除左兄弟结点的最后一个entry
                        leftSiblingNode.removeEntry(leftSiblingNode.size());
                    } else {
                        BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                        mergeNode.setLeaf(currentNode.isLeaf());
                        // 将左兄弟结点中的所有entry添加到合并结点中
                        for (int i = 1; i <= leftSiblingNode.size(); ++i) {
                            mergeNode.addEntry(leftSiblingNode.entryAt(i));
                            leftSiblingNode.setEntry(null, i);
                        }
                        // 将父亲结点中分割左兄弟结点与当前结点的entry添加到合并结点中
                        mergeNode.addEntry(parent.entryAt(index));
                        // 将当前结点中的所有entry添加到合并结点中
                        for (int i = 1; i <= currentNode.size(); ++i) {
                            mergeNode.addEntry(currentNode.entryAt(i));
                            currentNode.setEntry(null, i);
                        }
                        // 如果当前结点不是叶子结点，则还需要处理其子结点
                        if (!currentNode.isLeaf()) {
                            // 将左兄弟结点和当前结点中的所有子结点添加到合并结点中，索引从0开始，范围为[0, mergeNode.size()]
                            for (int i = 0; i <= mergeNode.size(); i++) {
                                if (i <= leftSiblingNode.size()) {
                                    mergeNode.setChild(leftSiblingNode.childAt(i), i);
                                    leftSiblingNode.setChild(null, i);
                                } else {
                                    // TODO:这里i - leftSiblingNode.size() - 1式子中的减一操作是为了让当前结点中的子结点们下标从0开始
                                    mergeNode.setChild(currentNode.childAt(i - leftSiblingNode.size() - 1), i);
                                    currentNode.setChild(null, i - leftSiblingNode.size() - 1);
                                }
                            }
                        }
                        // 删除父亲结点中分割左兄弟结点与当前结点的entry
                        parent.removeEntry(index);
                        // 删除父亲结点与左兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                        leftSiblingNode.setParent(null);
                        // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                        currentNode.setParent(null);
                        // 添加父亲结点与合并结点mergeNode的连接
                        parent.setChild(mergeNode, index - 1);
                        // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                        adjustNodeIfNecessaryAfterRemove(parent);
                    }
                } else {
                    // 情况5.2
                    if (rightSiblingNode.size() > minKeySize) {
                        // 将父结点的entry下移到当前结点中
                        currentNode.insertEntry(parent.entryAt(index + 1));
                        // 将右兄弟结点的第一个entry上移到父结点中
                        parent.setEntry(rightSiblingNode.entryAt(1), index + 1);
                        // 设置当前结点不是叶子结点，需要考虑到子结点的连接关系，将右兄弟结点的第一个子结点设置为当前结点的最后一个子结点
                        if (!currentNode.isLeaf()) {
                            currentNode.setChild(rightSiblingNode.childAt(0), currentNode.size());
                            rightSiblingNode.setChild(null, 0);
                        }
                        // 删除右兄弟结点的第一个entry，TODO：removeEntry方法会丢失对应entry右子结点的连接关系，所以这里不能用removeEntry方法
                        rightSiblingNode.leftShift();
                        return;
                    } else {
                        BTreeNode<K, V> mergeNode = new BTreeNode<>(t);
                        mergeNode.setLeaf(currentNode.isLeaf());
                        // 将当前结点中的所有entry添加到合并结点中
                        for (int i = 1; i <= currentNode.size(); ++i) {
                            mergeNode.addEntry(currentNode.entryAt(i));
                            currentNode.setEntry(null, i);
                        }
                        // 将父亲结点中分割右兄弟结点与当前结点的entry添加到合并结点中
                        mergeNode.addEntry(parent.entryAt(index + 1));
                        // 将右兄弟结点中的所有entry添加到合并结点中
                        for (int i = 1; i <= rightSiblingNode.size(); ++i) {
                            mergeNode.addEntry(rightSiblingNode.entryAt(i));
                            rightSiblingNode.setEntry(null, i);
                        }
                        // 如果当前结点不是叶子结点，则还需要处理其子结点
                        if (!currentNode.isLeaf()) {
                            // 将右兄弟结点和当前结点中的所有子结点添加到合并结点中，索引从0开始，范围为[0, mergeNode.size()]
                            for (int i = 0; i <= mergeNode.size(); i++) {
                                if (i <= currentNode.size()) {
                                    mergeNode.setChild(currentNode.childAt(i), i);
                                    currentNode.setChild(null, i);
                                } else {
                                    // TODO:这里i - currentNode.size() - 1式子中的减一操作是为了让右兄弟结点中的子结点们下标从0开始
                                    mergeNode.setChild(rightSiblingNode.childAt(i - currentNode.size() - 1), i);
                                    rightSiblingNode.setChild(null, i - currentNode.size() - 1);
                                }
                            }
                        }
                        // 删除父亲结点中分割右兄弟结点与当前结点的entry
                        parent.removeEntry(index + 1);
                        // 删除父亲结点与右兄弟结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                        rightSiblingNode.setParent(null);
                        // 删除父亲结点与当前结点的相关连接，TODO:因为removeEntry方法会调整子结点的连接关系，所以这里不需要调整父结点的索引
                        currentNode.setParent(null);
                        // 添加父亲结点与合并结点mergeNode的连接
                        parent.setChild(mergeNode, index);
                        // 调整父亲结点，因为父亲结点的entry数量减少了1，需要对其进行调整
                        adjustNodeIfNecessaryAfterRemove(parent);
                    }
                }
            }
        } else {
            // 该情况不存在
            throw new BTreeException("异常");
        }
    }

    /**
     * 如果B树中存在给定的键，则更新值。
     * 否则插入。
     *
     * @param key   - 键
     * @param value - 值
     * @return 如果B树中存在给定的键，则返回之前的值，否则null
     */
    public V put(K key, V value) {
        // 如果B树为空，则创建一个新的根结点
        if (root == null) {
            root = new BTreeNode<K, V>(t);
            root.setLeaf(true);
        }
        return insert(root, new Entry<K, V>(key, value));
    }

    /**
     * 从B树中删除一个与给定键关联的项。
     *
     * @param key - 给定的键
     * @return 如果B树中存在给定键关联的项，则返回删除的项，否则null
     */
    public V remove(K key) {
        Entry<K, V> oldEntry = remove(root, key);
        return oldEntry != null ? oldEntry.getValue() : null;
    }

    public void visualize() {
        if (root == null) {
            System.out.println("B树为空");
            return;
        }
        printHelper(root, "\t");
    }

    private static void printHelper(BTreeNode root, String start) {
        if (root == null) {
            return;
        }
        String mid = start.substring(0, start.lastIndexOf("\t")) + "└---";
        System.out.println(mid + root);
        if (root.children == null) {
            return;
        }
        for (BTreeNode node : root.children) {
            printHelper(node, start + "\t");
        }
    }
}
