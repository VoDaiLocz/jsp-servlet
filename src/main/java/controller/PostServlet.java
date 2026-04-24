package controller;

import dao.PostDAO;
import dao.UserDAO;
import dao.FollowDAO;
import model.Post;
import model.User;

import javax.servlet.*;
import javax.servlet.http.*;
import javax.servlet.annotation.*;
import java.io.IOException;
import java.util.List;
import java.util.ArrayList;

@WebServlet("/posts")
public class PostServlet extends HttpServlet {

    private PostDAO postDAO;
    private UserDAO userDAO;
    private FollowDAO followDAO;

    // Khởi tạo
    @Override
    public void init() throws ServletException {
        postDAO = new PostDAO();
        userDAO = new UserDAO();
        followDAO = new FollowDAO();
    }

    // ===================== GET =====================
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Lấy session
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");
        if (user == null) {
            response.sendRedirect("login");
            return;
        }
        request.setAttribute("user", user);

        int userId = user.getId();
        int limit = getIntParameter(request, "limit", 5);
        int offset = getIntParameter(request, "offset", 0);

        // ===== Lấy danh sách bài viết =====
        List<Post> posts = postDAO.getFeedPosts(userId, limit, offset);
        if ("true".equals(request.getParameter("partial"))) {
            writeFeedJson(response, posts);
            return;
        }

        request.setAttribute("posts", posts);
        request.setAttribute("feedLimit", limit);

        // ===== Gợi ý follow =====
        List<User> allUsers = userDAO.getAllUsers();
        List<Integer> followingIds = followDAO.getFollowingList(userId);

        List<User> suggestedUsers = new ArrayList<>();

        if (allUsers != null) {
            for (User u : allUsers) {
                if (u.getId() != userId &&
                    (followingIds == null || !followingIds.contains(u.getId()))) {
                    suggestedUsers.add(u);
                }
            }
        }

        request.setAttribute("suggestedUsers", suggestedUsers);
        request.getRequestDispatcher("/WEB-INF/views/posts.jsp")
               .forward(request, response);
    }

    // ===================== POST =====================
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        System.out.println("doPost() được gọi");

        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");

        if (user == null) {
            response.sendRedirect("login");
            return;
        }

        String title = request.getParameter("title");
        String body = request.getParameter("body");
        String status = request.getParameter("status");

        if (title != null && !title.trim().isEmpty()) {
            if (status == null) {
                status = "draft"; // mặc định nếu không tick
            }
            postDAO.createPost(user.getId(), title, body, status);
        }

        response.sendRedirect("posts");
    }

    // Hủy
    @Override
    public void destroy() {
        // cleanup nếu cần
    }

    private void writeFeedJson(HttpServletResponse response, List<Post> posts) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        StringBuilder json = new StringBuilder();
        json.append("{\"posts\":[");

        for (int i = 0; i < posts.size(); i++) {
            Post post = posts.get(i);
            if (i > 0) {
                json.append(",");
            }
            json.append("{")
                .append("\"id\":").append(post.getId()).append(",")
                .append("\"title\":\"").append(escapeJson(post.getTitle())).append("\",")
                .append("\"body\":\"").append(escapeJson(post.getBody())).append("\",")
                .append("\"status\":\"").append(escapeJson(post.getStatus())).append("\",")
                .append("\"createdAt\":\"").append(escapeJson(String.valueOf(post.getCreatedAt()))).append("\",")
                .append("\"authorUsername\":\"").append(escapeJson(post.getAuthorUsername())).append("\"")
                .append("}");
        }

        json.append("]}");
        response.getWriter().write(json.toString());
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }

    private int getIntParameter(HttpServletRequest request, String name, int defaultValue) {
        try {
            int value = Integer.parseInt(request.getParameter(name));
            if ("limit".equals(name) && value > 10) {
                return 10;
            }
            return Math.max(value, 0);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
