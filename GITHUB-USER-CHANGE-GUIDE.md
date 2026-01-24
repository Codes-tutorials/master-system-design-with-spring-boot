# 🔄 GitHub User Change Guide

## ✅ Changes Made

### 1. Git Global Configuration Updated
- **Username**: Changed to `Codes-tutorials`
- **Email**: Changed to `codes.tutorials@example.com`
- **Credential Helper**: Set to `manager` (Windows Credential Manager)

### 2. Cached Credentials Cleared
- Removed cached GitHub credentials from Windows Credential Manager
- This ensures you'll be prompted for new credentials on next push

## 🚀 Next Steps

### Option 1: Use Personal Access Token (Recommended)
1. Go to GitHub.com and log in to the **Codes-tutorials** account
2. Navigate to: Settings → Developer settings → Personal access tokens → Tokens (classic)
3. Generate a new token with `repo` permissions
4. When prompted for password during git push, use the token instead

### Option 2: Use GitHub CLI
```cmd
# Install GitHub CLI if not already installed
# Then authenticate with Codes-tutorials account
gh auth login
```

### Option 3: Use SSH Key
```cmd
# Generate new SSH key
ssh-keygen -t rsa -b 4096 -C "codes.tutorials@example.com"

# Add to GitHub account (Codes-tutorials)
# Then change remote URL to SSH
git remote set-url origin git@github.com:Codes-tutorials/spring-boot-demo-projects-2.git
```

## 🧪 Test the Configuration

Run this command to test:
```cmd
git push origin main
```

You should be prompted to authenticate with the new account.

## 📋 Current Configuration

```
User Name: Codes-tutorials
User Email: codes.tutorials@example.com
Remote URL: https://github.com/Codes-tutorials/spring-boot-demo-projects-2.git
```

## 🔧 Troubleshooting

### If you still see hello-umesh authentication:
1. Clear browser cache and cookies for GitHub
2. Log out of GitHub in your browser
3. Log in with Codes-tutorials account
4. Try the git push again

### If authentication fails:
1. Make sure you're using the correct credentials for Codes-tutorials
2. Check if 2FA is enabled on the account
3. Use Personal Access Token instead of password

### To verify current user:
```cmd
git config --global user.name
git config --global user.email
```

## 📝 Important Notes

- The change affects all Git repositories on this machine
- You may need to update credentials for other repositories
- Consider using SSH keys for better security
- Personal Access Tokens are more secure than passwords

## 🎯 Success Indicators

✅ Git config shows Codes-tutorials as username
✅ Cached credentials cleared
✅ Next push will prompt for Codes-tutorials authentication
✅ All future commits will be attributed to Codes-tutorials

---

**Ready to use the Codes-tutorials GitHub account!** 🚀