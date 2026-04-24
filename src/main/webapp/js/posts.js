// Xử lý toggle switch trạng thái Published / Draft cho form đăng bài
const toggle = document.getElementById('statusToggle');
const toggleText = document.getElementById('toggleStatusText');

function updateToggleText() {
    if (!toggle || !toggleText) return;
    if (toggle.checked) {
        toggleText.textContent = 'Published';
        toggleText.style.color = '#22c55e';
    } else {
        toggleText.textContent = 'Draft';
        toggleText.style.color = '#64748b';
    }
}

if (toggle) {
    toggle.addEventListener('change', updateToggleText);
    updateToggleText();
}

const feedList = document.getElementById('feedList');
const feedLoaderText = document.getElementById('feedLoaderText');
let isLoadingFeed = false;
let hasMoreFeed = true;

function escapeHtml(value) {
    return String(value || '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#x27;');
}

function createPostHtml(post) {
    return `
        <div class="post" data-post-id="${post.id}">
            <div class="content">
                <h4>${escapeHtml(post.title)}</h4>
                <div class="meta">
                    <span><i class="fas fa-user"></i> ${escapeHtml(post.authorUsername)}</span>
                    <span><i class="far fa-clock"></i> ${escapeHtml(post.createdAt)}</span>
                    <span class="status-badge status-published-badge">
                        <i class="fas fa-globe"></i> Công khai
                    </span>
                </div>
                <div class="post-body">${escapeHtml(post.body)}</div>
                <div class="post-actions">
                    <button class="action-btn like" type="button" onclick="alert('Đã thích bài viết!')">
                        <i class="far fa-heart"></i> Thích
                    </button>
                    <button class="action-btn" type="button" onclick="alert('Mở comment!')">
                        <i class="far fa-comment"></i> Bình luận
                    </button>
                    <button class="action-btn" type="button" onclick="alert('Chia sẻ!')">
                        <i class="far fa-share-square"></i> Chia sẻ
                    </button>
                </div>
            </div>
        </div>
    `;
}

async function loadMoreFeed() {
    if (!feedList || isLoadingFeed || !hasMoreFeed) return;

    isLoadingFeed = true;
    if (feedLoaderText) {
        feedLoaderText.textContent = 'Đang tải thêm bài viết...';
    }

    const limit = Number(feedList.dataset.limit || 5);
    const offset = Number(feedList.dataset.offset || 0);
    const url = `posts?partial=true&limit=${limit}&offset=${offset}`;

    try {
        const response = await fetch(url);
        const data = await response.json();
        const posts = data.posts || [];

        if (posts.length === 0) {
            hasMoreFeed = false;
            if (feedLoaderText) {
                feedLoaderText.textContent = 'Đã hết bài viết trong new feed.';
            }
            return;
        }

        feedList.insertAdjacentHTML('beforeend', posts.map(createPostHtml).join(''));
        feedList.dataset.offset = String(offset + posts.length);
        if (feedLoaderText) {
            feedLoaderText.textContent = 'Cuộn xuống để xem thêm bài viết.';
        }
    } catch (error) {
        if (feedLoaderText) {
            feedLoaderText.textContent = 'Không tải được bài viết, vui lòng thử lại.';
        }
    } finally {
        isLoadingFeed = false;
    }
}

window.addEventListener('scroll', function () {
    const nearBottom = window.innerHeight + window.scrollY >= document.body.offsetHeight - 200;
    if (nearBottom) {
        loadMoreFeed();
    }
});
