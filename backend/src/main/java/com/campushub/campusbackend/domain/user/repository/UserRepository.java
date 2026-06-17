package com.campushub.campusbackend.domain.user.repository;

import com.campushub.campusbackend.domain.user.model.User;
import java.util.List;
import java.util.Optional;

/**
 * 用户仓储接口。
 */
@SuppressWarnings("unused")
public interface UserRepository {

	/**
	 * 按学号查询用户。
	 *
	 * @param studentId 学号
	 * @return 用户（存在时）
	 */
	Optional<User> findByStudentId(String studentId);

	/**
	 * 按用户ID查询用户。
	 *
	 * @param userId 用户ID
	 * @return 用户（存在时）
	 */
	@SuppressWarnings("unused")
	Optional<User> findById(Long userId);

	/**
	 * 查询全部用户。
	 *
	 * @return 用户列表
	 */
	@SuppressWarnings("unused")
	List<User> findAll();

	/**
	 * 判断学号是否已存在。
	 *
	 * @param studentId 学号
	 * @return true 表示已存在
	 */
	boolean existsByStudentId(String studentId);

	/**
	 * 保存用户。
	 *
	 * @param user 待保存用户
	 * @return 保存后的用户
	 */
	void save(User user);

	/**
	 * 根据ID列表批量查询用户。
	 *
	 * @param userIds 用户ID列表
	 * @return 用户列表
	 */
	List<User> findAllByIds(List<Long> userIds);

	/**
	 * 分页查询用户列表。
	 *
	 * @param keyword 关键字（模糊匹配学号、昵称、邮箱）
	 * @param status 用户状态筛选，为空则查询全部
	 * @param page 页码（从1开始）
	 * @param pageSize 每页数量
	 * @return 用户列表
	 */
	List<User> findUsers(String keyword, com.campushub.campusbackend.domain.user.enums.UserStatus status, int page, int pageSize);

	/**
	 * 统计符合条件的用户总数。
	 *
	 * @param keyword 关键字
	 * @param status 用户状态筛选
	 * @return 总数
	 */
	long countUsers(String keyword, com.campushub.campusbackend.domain.user.enums.UserStatus status);
}
